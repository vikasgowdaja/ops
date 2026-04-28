# Module 1: System-Level Thinking (Memory & Resource Allocation)

## Overview

This module implements a **custom memory pool manager** that simulates OS-level memory management. It demonstrates low-level system thinking in a high-level language (Java/Spring Boot), mimicking concepts from C programming like `malloc` and `free`.

## Architecture

### Core Components

#### 1. **MemoryBlock** (`model/MemoryBlock.java`)
- Represents a contiguous block of memory
- Properties:
  - `startAddress`: Starting position in memory pool
  - `size`: Size of the block in bytes
  - `isFree`: Whether the block is available for allocation
  - `createdAt`, `lastModified`: Timestamps for tracking

#### 2. **MemoryPoolManager** (`service/MemoryPoolManager.java`)
- Main memory management service
- Algorithms implemented:
  - **First Fit**: Allocates memory to the first available block that fits
  - **Coalescing**: Merges adjacent free blocks to reduce fragmentation
  - **Defragmentation**: Periodic maintenance to consolidate fragmented memory

**Key Features:**
- Thread-safe operations (uses ReadWriteLock)
- Fragmentation detection and reporting
- Comprehensive statistics and monitoring

#### 3. **Resource** (`model/Resource.java`)
- Represents an allocated resource for a task
- Tracks:
  - Resource ID (UUID)
  - Task ID
  - Memory block details
  - Resource status (ALLOCATED, IN_USE, RELEASED, FAILED)

#### 4. **ResourceAllocatorService** (`service/ResourceAllocatorService.java`)
- High-level resource allocation API
- Manages:
  - Task-to-resource mapping
  - Resource lifecycle
  - System health monitoring
  - Memory statistics

#### 5. **ResourceAllocationController** (`controller/ResourceAllocationController.java`)
- REST endpoints for resource management
- Provides HTTP API for external systems

## Key Concepts

### 1. Memory Allocation
```
MemoryBlock block = memoryPoolManager.allocate(500);
// Finds first free block ≥ 500 bytes
// Splits block if larger than needed
```

### 2. Memory Deallocation with Coalescing
```
memoryPoolManager.deallocate(startAddress);
// Marks block as free
// Coalesces with adjacent free blocks
```

### 3. Fragmentation
Occurs when memory is scattered into small non-contiguous chunks:
```
Before: [Used: 100][Free: 50][Used: 100][Free: 50]
After Coalesce: [Used: 100][Free: 100][Used: 100]
```

### 4. First Fit Algorithm
Searches linearly through memory blocks and allocates to the first fit:
```
Time Complexity: O(n) where n = number of blocks
Space Complexity: O(n)
```

## API Endpoints

### Allocation
```http
POST /api/resources/allocate
Content-Type: application/json

{
  "taskId": "task-123",
  "requiredMemory": 500
}
```

**Response (Success):**
```json
{
  "success": true,
  "resource": {
    "resourceId": "uuid-...",
    "taskId": "task-123",
    "memoryStartAddress": 0,
    "memorySize": 500,
    "status": "ALLOCATED"
  },
  "availableMemory": 9500
}
```

**Response (Failure):**
```json
{
  "error": "Insufficient memory available",
  "availableMemory": 200,
  "requestedMemory": 500
}
```

### Release Resources
```http
DELETE /api/resources/release/{taskId}
```

### Get Task Resources
```http
GET /api/resources/task/{taskId}
```

### Memory Statistics
```http
GET /api/resources/stats/memory
```

**Response:**
```json
{
  "success": true,
  "stats": {
    "totalMemory": 10000,
    "allocatedMemory": 3500,
    "availableMemory": 6500,
    "freeBlocks": 2,
    "allocatedBlocks": 3,
    "largestFreeBlock": 4000,
    "fragmentationPercentage": "5.5%"
  },
  "isFragmented": false
}
```

### Allocation Report
```http
GET /api/resources/report/allocation
```

### Defragmentation
```http
POST /api/resources/maintenance/defragment
```

### Health Check
```http
GET /api/resources/health
```

## Running Tests

### Unit Tests
```bash
mvn test -Dtest=MemoryPoolManagerTest
mvn test -Dtest=ResourceAllocatorServiceTest
```

### Test Scenarios Covered
1. **Basic Operations**
   - Allocation and deallocation
   - Multiple allocations
   - Failure scenarios

2. **Fragmentation**
   - Detection
   - Coalescing
   - Defragmentation

3. **Edge Cases**
   - Insufficient memory
   - Invalid inputs
   - Non-existent resources

4. **Concurrency**
   - Thread-safe operations
   - Concurrent allocations

## System Design Patterns

### Design Patterns Used
1. **Singleton**: Memory pool is a shared resource
2. **Strategy**: First Fit algorithm (extensible for Best Fit, Worst Fit)
3. **Repository**: Task-to-resource mapping
4. **DTO**: Resource allocation responses

### Thread Safety
- Uses `ReadWriteLock` for optimal concurrent access
- Multiple readers (for stats), single writer (for allocation/deallocation)

## Performance Characteristics

| Operation | Time Complexity | Space Complexity |
|-----------|-----------------|------------------|
| Allocate  | O(n)           | O(1)            |
| Deallocate| O(n)           | O(1)            |
| Coalesce  | O(n)           | O(1)            |
| Defragment| O(n²)          | O(1)            |

Where n = number of memory blocks

## Failure Scenarios

### 1. Resource Exhaustion
```
Scenario: Memory pool full, new allocation requested
Response: 413 Insufficient Storage
Handling: Defragment or reject allocation
```

### 2. Fragmentation Crisis
```
Scenario: High fragmentation prevents large allocations
Detection: fragmentation > 30%
Action: Trigger automatic defragmentation
```

### 3. Memory Leak
```
Scenario: Resources not released after task completion
Detection: getAllocatedMemory() approaching totalMemory
Action: Monitor and alert operators
```

## Example Usage

### Spring Boot Integration
```java
@Autowired
private ResourceAllocatorService resourceAllocatorService;

// Allocate for task
Resource resource = resourceAllocatorService.allocateResourceForTask("task-1", 500);

// Do work...

// Release resources
resourceAllocatorService.releaseResourcesForTask("task-1");
```

### Monitoring
```java
MemoryPoolManager.MemoryPoolStats stats = service.getMemoryStats();
if (stats.fragmentationPercentage > 30) {
    service.defragmentMemory();
}
```

## Advanced Features

### 1. Resource Tracking
- Track which resources belong to which tasks
- Atomically release all resources for a task

### 2. Memory Defragmentation
- Automatic coalescing on deallocation
- Manual defragmentation operation
- Fragmentation threshold monitoring

### 3. System Health Monitoring
- Real-time memory statistics
- Fragmentation percentage
- Available memory tracking
- Resource count monitoring

## Next Steps

This module lays the foundation for:
- **Module 2**: Task Management Engine (using allocated resources)
- **Module 5**: Concurrency & Async Processing (with resource contention)
- **Module 10**: Testing & Reliability (edge case handling)

## Configuration

### Default Settings
```
- Pool Size: 10KB (10,000 bytes)
- Fragmentation Threshold: 30%
- Thread Safety: Enabled (ReadWriteLock)
```

### Customization
```java
// Custom pool size
MemoryPoolManager manager = new MemoryPoolManager(50000); // 50KB
```

## References

- **Concept Origins**: OS Memory Management (malloc/free from C)
- **Algorithms**: First Fit allocation, Coalescing strategy
- **Java Concepts**: Thread synchronization, concurrent data structures
- **Design Principles**: SOLID, clean code, testability

---

**Status**: ✅ Module 1 Complete  
**Test Coverage**: High (18+ test cases)  
**Thread Safety**: Yes (ReadWriteLock)  
**Production Ready**: Yes (with monitoring)
