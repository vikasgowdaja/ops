# Module 2: Task Management Engine (Core CRUD + ADT Thinking)

## Overview

This module implements a **comprehensive task management engine** with core CRUD operations, task scheduling using Queue and PriorityQueue data structures, and advanced retry/failure handling logic.

## Architecture

### Core Components

#### 1. **User** (`model/User.java`)
- Represents system users
- Properties: userId, username, email, role (ADMIN, USER, MANAGER), isActive status
- Tracks creation and update timestamps

#### 2. **Task** (`model/Task.java`)
- Represents a task with status and priority
- **Bit-Level Status Tracking** (Preview of Module 3):
  - Bit 0 (1):   PENDING
  - Bit 1 (2):   RUNNING
  - Bit 2 (4):   COMPLETED
  - Bit 3 (8):   FAILED
  - Bit 4 (16):  RETRYING
  - Bit 5 (32):  BLOCKED
- Properties:
  - Priority: 1-5 (5 = highest)
  - Required Memory: resource allocation
  - Retry Logic: retryCount, maxRetries
  - Timing: createdAt, startedAt, completedAt

**Status Bit Operations:**
```java
task.setStatusBit(STATUS_RUNNING);      // Mark running
task.clearStatusBit(STATUS_RUNNING);    // Clear bit
task.hasStatusBit(STATUS_RUNNING);      // Check status
task.markRunning();                     // Helper method
task.markCompleted();                   // Helper method
```

#### 3. **ExecutionLog** (`model/ExecutionLog.java`)
- Tracks task execution history
- Properties:
  - Status (RUNNING, COMPLETED, FAILED)
  - Timing: startTime, endTime, duration
  - Results: result, errorMessage
  - Resource usage: memoryUsed
  - Execution number (for retries)

#### 4. **TaskSchedulerService** (`service/TaskSchedulerService.java`)
- Implements multiple scheduling algorithms
- **Strategies:**

**FIFO (First In First Out):**
```java
Queue<Task> fifoQueue = new ConcurrentLinkedQueue<>();
// Tasks are executed in order of arrival
```

**Priority Queue:**
```java
PriorityQueue<Task> priorityQueue = new PriorityQueue<>((t1, t2) -> {
    // Higher priority (5) first
    int priorityCompare = Integer.compare(t2.getPriority(), t1.getPriority());
    if (priorityCompare != 0) return priorityCompare;
    // Same priority: FIFO by creation time
    return Long.compare(t1.getCreatedAt(), t2.getCreatedAt());
});
```

**Key Methods:**
- `addTask(Task)` - Add task to queue
- `getNextTask()` - Retrieve and remove next task
- `peekNextTask()` - View next task without removal
- `reQueueTask(Task)` - Re-queue for retry
- `getStats()` - Scheduler statistics

#### 5. **TaskManagementService** (`service/TaskManagementService.java`)
- High-level CRUD and lifecycle management
- Orchestrates between scheduler and resource allocator
- **Key Responsibilities:**
  - Create, read, update, delete tasks
  - Schedule tasks
  - Execute tasks (with resource allocation)
  - Complete tasks
  - Handle failures with retry logic
  - Manage users and execution history

**Task Lifecycle:**
```
CREATE → SCHEDULE → EXECUTE → COMPLETE
                  ↓
              FAIL → RETRY (if retryable)
                  ↓
            FAIL PERMANENTLY
```

#### 6. **TaskManagementController** (`controller/TaskManagementController.java`)
- REST API endpoints for all task operations
- Stateless HTTP interface

### Data Structures Used (ADT Thinking)

| Data Structure | Purpose | Time Complexity |
|---|---|---|
| Queue (FIFO) | FIFO scheduling | O(1) add/remove |
| PriorityQueue | Priority-based scheduling | O(log n) add/remove |
| ConcurrentHashMap | Task storage | O(1) average |
| List/ArrayList | User-task relationships | O(n) iteration |

## Key Algorithms

### 1. Priority Queue Scheduling
```
Input: Multiple tasks with priorities 1-5
Process: Sort by priority (descending), then by creation time
Output: Tasks executed highest priority first
Time Complexity: O(log n) per operation
```

### 2. Retry Logic
```
1. Task execution fails
2. Check if retryCount < maxRetries
3. If yes: increment retryCount, set status to RETRYING, re-queue
4. If no: mark as FAILED permanently
```

### 3. Resource Allocation During Execution
```
1. Get next task from scheduler
2. Allocate resources (memory) for task
3. If allocation fails: cannot execute, skip
4. If allocation succeeds: mark task RUNNING
5. On completion: release resources
```

## REST API Endpoints

### Task Management
```http
POST /api/tasks/create                          # Create task
POST /api/tasks/create-and-schedule             # Create and schedule
GET /api/tasks/{taskId}                         # Get task
PUT /api/tasks/{taskId}                         # Update task
DELETE /api/tasks/{taskId}                      # Delete task
GET /api/tasks/user/{userId}                    # Get user's tasks
```

### Task Status Operations
```http
GET /api/tasks/status/pending                   # Get pending tasks
GET /api/tasks/status/running                   # Get running tasks
GET /api/tasks/status/completed                 # Get completed tasks
POST /api/tasks/{taskId}/execute                # Execute task
POST /api/tasks/{taskId}/complete               # Complete task
POST /api/tasks/{taskId}/fail                   # Mark as failed
GET /api/tasks/{taskId}/history                 # Execution history
```

### Scheduler Operations
```http
GET /api/tasks/scheduler/next                   # Get next task from queue
GET /api/tasks/scheduler/peek                   # Peek at next task
GET /api/tasks/scheduler/stats                  # Scheduler statistics
```

### Statistics
```http
GET /api/tasks/stats                            # Task management stats
```

### User Management
```http
POST /api/tasks/users/create                    # Create user
```

## Example Workflows

### Workflow 1: Create and Execute Task
```bash
# 1. Create user
POST /api/tasks/users/create
{ "username": "alice", "email": "alice@example.com", "role": "USER" }

# 2. Create and schedule task
POST /api/tasks/create-and-schedule
{ 
  "userId": "user-123",
  "taskName": "Process Data",
  "description": "Batch processing",
  "priority": 4,
  "requiredMemory": 500
}

# 3. Execute task
POST /api/tasks/task-456/execute

# 4. Complete task
POST /api/tasks/task-456/complete
{ "result": "Processed 10000 records" }
```

### Workflow 2: Task Retry on Failure
```bash
# 1. Fail task (with retryable scenario)
POST /api/tasks/task-456/fail
{ "errorMessage": "Network timeout" }

# Task is automatically re-queued

# 2. Get next task (will get retried task)
GET /api/tasks/scheduler/next

# 3. Complete retry
POST /api/tasks/task-456/complete
{ "result": "Completed on retry" }
```

## Test Coverage

### TaskSchedulerServiceTest (12 tests)
- FIFO scheduling order
- Priority queue ordering
- Peek operations
- Re-queue functionality
- Task completion marking
- Scheduler statistics
- Queue clearing
- Priority-based tie-breaking
- Complex scheduling scenarios

### TaskManagementServiceTest (20+ tests)
- User CRUD operations
- Task CRUD operations
- Task lifecycle (create → execute → complete)
- Task failure and retry logic
- Resource allocation during execution
- Execution history tracking
- Status management
- Statistics calculation
- Multiple users with multiple tasks
- Bit-level status operations

## Performance Characteristics

| Operation | Time Complexity | Space Complexity |
|-----------|-----------------|------------------|
| FIFO Add | O(1) | O(1) |
| FIFO Remove | O(1) | O(1) |
| Priority Add | O(log n) | O(1) |
| Priority Remove | O(log n) | O(1) |
| Task Creation | O(1) | O(1) |
| Get Task | O(1) | - |
| Get User Tasks | O(k) | O(k) |

Where n = queue size, k = number of user's tasks

## Design Patterns

### 1. **Strategy Pattern** (Scheduling)
- Pluggable scheduling strategies (FIFO, Priority, Round-Robin)
- Easy to extend with new algorithms

### 2. **Repository Pattern** (Data Access)
- ConcurrentHashMap for in-memory storage
- Easily replaceable with database layer

### 3. **Command Pattern** (Task Execution)
- Task as encapsulated unit of work
- Can be queued, cancelled, retried

### 4. **Observer Pattern** (Future Enhancement)
- Execution log can notify listeners of completion

## Thread Safety

- **ConcurrentHashMap** for all data maps
- **ReadWriteLock** in scheduler for stats operations
- **Atomic operations** for task status updates
- **Synchronized** retry logic for consistent state

## Integration with Module 1

- **Resource Allocator** integration for memory management
- Tasks request memory based on `requiredMemory` field
- Execution fails if insufficient memory
- Resources released on task completion/failure

## Extension Points

### For Future Modules
1. **Module 3**: Bit-level optimization (already implemented in Task status)
2. **Module 4**: Service layer patterns (already implemented)
3. **Module 5**: Async execution with CompletableFuture
4. **Module 6**: Database persistence
5. **Module 7**: Caching for frequently accessed tasks

## Configuration

```java
// Default pool size for scheduler
private static final int DEFAULT_POOL_SIZE = 10000;

// Default scheduling strategy
SchedulingStrategy strategy = PRIORITY_QUEUE;

// Task retry configuration (per task)
task.setMaxRetries(3);
```

## Monitoring and Observability

### Scheduler Stats
```json
{
  "strategy": "PRIORITY_QUEUE",
  "pendingTasks": 5,
  "totalScheduled": 150,
  "totalCompleted": 145,
  "activeOrWaiting": 5
}
```

### Task Management Stats
```json
{
  "totalTasks": 100,
  "totalUsers": 10,
  "totalExecutionLogs": 120,
  "pendingTasks": 5,
  "runningTasks": 3,
  "completedTasks": 90,
  "failedTasks": 2
}
```

## Failure Scenarios Handled

1. **Insufficient Memory** → Execution fails, task remains pending
2. **Task Execution Error** → Recorded in log, retried if configured
3. **Resource Exhaustion** → Task queued, executed when resources available
4. **Inactive User** → Cannot create tasks for inactive users
5. **Non-existent Task** → Graceful 404 response

## Next Steps

This module provides the foundation for:
- **Module 3**: Bit-level status optimization (already in Task model)
- **Module 5**: Concurrent execution with thread pools
- **Module 10**: Unit testing strategies (implemented)

---

**Status**: ✅ Module 2 Complete  
**Test Coverage**: 30+ test cases  
**API Endpoints**: 15+ REST endpoints  
**Thread Safety**: Fully thread-safe  
**Production Ready**: Yes (with database integration)
