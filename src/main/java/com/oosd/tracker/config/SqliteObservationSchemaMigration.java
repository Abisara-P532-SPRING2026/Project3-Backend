package com.oosd.tracker.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Set;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Hibernate {@code ddl-auto=update} does not reliably relax NOT NULL on SQLite when mappings
 * change. Legacy DBs may still require {@code presence}, {@code amount}, {@code unit}, and
 * subclass FK columns for every row, which breaks single-table inheritance for measurements.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SqliteObservationSchemaMigration implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(SqliteObservationSchemaMigration.class);

    private final DataSource dataSource;

    public SqliteObservationSchemaMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            if (!isSqlite(connection) || !tableExists(connection, "observation")) {
                return;
            }
            boolean needsNullableFix = needsSubclassColumnNullableFix(connection);
            boolean missingSourceColumn = !columnExists(connection, "observation", "source");
            boolean missingAnomalyColumn = !columnExists(connection, "observation", "anomaly_flag");
            boolean missingActingUserColumn = !columnExists(connection, "observation", "acting_user");
            if (!needsNullableFix && !missingSourceColumn && !missingAnomalyColumn && !missingActingUserColumn) {
                return;
            }
            LOGGER.warn(
                    "Repairing SQLite observation table: subclass-only columns must allow NULL (single-table inheritance)."
            );
            migrateObservationTable(connection);
        }
    }

    private static boolean isSqlite(Connection connection) throws Exception {
        DatabaseMetaData metaData = connection.getMetaData();
        return metaData != null
                && metaData.getURL() != null
                && metaData.getURL().toLowerCase().startsWith("jdbc:sqlite");
    }

    private static boolean tableExists(Connection connection, String tableName) throws Exception {
        try (ResultSet rs = connection.getMetaData().getTables(null, null, tableName, new String[] { "TABLE" })) {
            return rs.next();
        }
    }

    private static boolean columnExists(Connection connection, String tableName, String columnName) throws Exception {
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery("PRAGMA table_info(" + tableName + ")")) {
            while (rs.next()) {
                String existingColumn = rs.getString("name");
                if (existingColumn != null && existingColumn.equalsIgnoreCase(columnName)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Detect legacy schema where subclass-only columns were incorrectly NOT NULL in single-table inheritance.
     */
    private static boolean needsSubclassColumnNullableFix(Connection connection) throws Exception {
        Set<String> subclassOnlyColumns = Set.of(
                "presence",
                "amount",
                "unit",
                "phenomenon_id",
                "measurement_phenomenon_type_id"
        );
        try (Statement statement = connection.createStatement();
                ResultSet rs = statement.executeQuery("PRAGMA table_info(observation)")) {
            while (rs.next()) {
                String columnName = rs.getString("name");
                if (columnName != null
                        && subclassOnlyColumns.contains(columnName.toLowerCase())
                        && rs.getInt("notnull") == 1) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void migrateObservationTable(Connection connection) throws Exception {
        boolean previousAutoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    """
                    CREATE TABLE observation__st_migrate (
                      observation_type varchar(31) not null,
                      id integer not null,
                      applicability_time timestamp not null,
                      recording_time timestamp not null,
                      rejection_reason clob,
                      source varchar(255) not null,
                      anomaly_flag boolean,
                      acting_user varchar(255),
                      status varchar(255) not null,
                      presence varchar(255),
                      amount numeric(12,4),
                      unit varchar(255),
                      patient_id bigint not null,
                      protocol_id bigint,
                      phenomenon_id bigint,
                      measurement_phenomenon_type_id bigint,
                      primary key (id)
                    )
                    """
            );
            statement.executeUpdate(
                    """
                    INSERT INTO observation__st_migrate (
                      observation_type, id, applicability_time, recording_time, rejection_reason, source, anomaly_flag, acting_user, status,
                      presence, amount, unit, patient_id, protocol_id, phenomenon_id, measurement_phenomenon_type_id
                    )
                    SELECT observation_type, id, applicability_time, recording_time, rejection_reason, 'MANUAL', null, null, status,
                      presence, amount, unit, patient_id, protocol_id, phenomenon_id, measurement_phenomenon_type_id
                    FROM observation
                    """
            );
            statement.executeUpdate("DROP TABLE observation");
            statement.executeUpdate("ALTER TABLE observation__st_migrate RENAME TO observation");
            connection.commit();
            LOGGER.info("SQLite observation table repair finished.");
        } catch (Exception e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }
}
