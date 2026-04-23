# Week 2 Design Retrospective

## Change 1: Multiple Diagnosis Strategies

- **Modified**
  - `engine/DiagnosisEngine`
  - `strategy/DiagnosisStrategy`
  - `strategy/SimpleConjunctiveStrategy`
  - `controller/DiagnosisController`
  - `dto/InferenceResponse`
  - `config/DataSeeder`
- **Added**
  - `strategy/WeightedScoringStrategy`
  - `config/DiagnosisStrategyConfig`
  - `domain/model/AssociativeFunctionWeight`
  - `resource/AssociativeFunctionWeightResourceAccess`
  - `engine/DiagnosisDecision`
  - `controller/AssociativeFunctionController`
  - `dto/AssociativeFunctionResponse`
  - `dto/UpdateRuleStrategyRequest`
  - `dto/InferenceEvidenceResponse`
- **Untouched**
  - `manager/ObservationManager`
  - observation recording controllers and resource interfaces

**Unexpected touch:** `controller/DiagnosisController` and `dto/InferenceResponse` changed to return strategy/evidence in the response.  
**How to avoid next time:** isolate response projection behind a `DiagnosisViewAssembler` so engine changes do not force controller DTO edits.

## Change 2: Decoratable Observation Pipeline

- **Modified**
  - `processor/ObservationRequest`
  - `processor/BaseObservationProcessor`
  - `factory/ObservationFactory`
  - `manager/ObservationManager`
  - `domain/model/Observation`
  - `dto/ObservationResponse`
  - `controller/ObservationController`
- **Added**
  - `processor/UnitValidationDecorator`
  - `processor/AnomalyFlaggingDecorator`
  - `processor/AuditStampingDecorator`
- **Untouched**
  - `controller/PatientController`
  - `resource/*` repository interfaces for non-observation features

**Unexpected touch:** `domain/model/Observation` needed fields (`anomalyFlag`, `actingUser`) so pipeline decorations could persist.  
**How to avoid next time:** define an extensible metadata/value object for observation write attributes at Week 1 to avoid base entity shape changes.

## Change 3: Multi-User and Command Undo

- **Modified**
  - `command/CommandLogService`
  - `manager/LogManager`
  - `controller/LogController`
  - `dto/CommandLogResponse`
  - `config/DataSeeder`
  - `config/CorsConfig`
  - command payload emitters (`RecordMeasurementCommand`, `RecordCategoryObservationCommand`)
- **Added**
  - `domain/model/TrackerUser`
  - `domain/model/UserRole`
  - `resource/TrackerUserResourceAccess`
  - `service/UserContextService`
  - `service/CommandUndoService`
  - `controller/UserController`
  - `dto/UserResponse`
  - `dto/LoginRequest`
- **Untouched**
  - `manager/PatientManager`
  - `manager/CatalogueManager`

**Unexpected touch:** command payload format had to include persisted observation IDs to make undo deterministic.  
**How to avoid next time:** command log schema should store a typed target reference (`targetType`, `targetId`) in Week 1 instead of relying on opaque JSON payload parsing.

## Change 4: Concept Hierarchy and Propagation

- **Modified**
  - `resource/PhenomenonResourceAccess`
- **Added**
  - `listener/PropagationListener`
  - `controller/PhenomenonController`
  - `dto/UpdateParentConceptRequest`
- **Untouched**
  - existing listeners (`listener/AuditLogListener`, `listener/RuleEvaluationListener`) remained unchanged

**Unexpected touch:** none at the listener architecture level; observer extension worked as intended.  
**Residual design debt:** hierarchy write API was added as separate endpoints. A dedicated `PhenomenonManager` service could reduce controller/repository coupling.

