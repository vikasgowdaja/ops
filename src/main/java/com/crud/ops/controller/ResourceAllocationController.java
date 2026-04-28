package com.crud.ops.controller;

import com.crud.ops.model.Resource;
import com.crud.ops.service.MemoryPoolManager;
import com.crud.ops.service.ResourceAllocatorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Resource Allocation Controller - exposes resource management APIs.
 * 
 * Endpoints for:
 * - Allocating resources for tasks
 * - Releasing resources
 * - Monitoring memory usage and fragmentation
 * - Viewing allocation reports
 */
@RestController
@RequestMapping("/api/resources")
public class ResourceAllocationController {
    
    private final ResourceAllocatorService resourceAllocatorService;
    private final MemoryPoolManager memoryPoolManager;

    @Autowired
    public ResourceAllocationController(ResourceAllocatorService resourceAllocatorService,
                                       MemoryPoolManager memoryPoolManager) {
        this.resourceAllocatorService = resourceAllocatorService;
        this.memoryPoolManager = memoryPoolManager;
    }

    /**
     * Allocate resources for a task.
     * 
     * Request body: { "taskId": "task-123", "requiredMemory": 500 }
     */
    @PostMapping("/allocate")
    public ResponseEntity<Map<String, Object>> allocateResource(
            @RequestBody AllocationRequest request) {
        
        if (request.getTaskId() == null || request.getRequiredMemory() <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Invalid taskId or requiredMemory"));
        }

        Resource resource = resourceAllocatorService.allocateResourceForTask(
                request.getTaskId(),
                request.getRequiredMemory()
        );

        if (resource == null) {
            return ResponseEntity.status(HttpStatus.INSUFFICIENT_STORAGE)
                    .body(Map.of(
                            "error", "Insufficient memory available",
                            "availableMemory", memoryPoolManager.getTotalAvailableMemory(),
                            "requestedMemory", request.getRequiredMemory()
                    ));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "resource", resource,
                "availableMemory", memoryPoolManager.getTotalAvailableMemory()
        ));
    }

    /**
     * Release resources for a task.
     * 
     * Path: /api/resources/release/{taskId}
     */
    @DeleteMapping("/release/{taskId}")
    public ResponseEntity<Map<String, Object>> releaseTaskResources(
            @PathVariable String taskId) {
        
        boolean released = resourceAllocatorService.releaseResourcesForTask(taskId);
        
        if (released) {
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Resources released successfully",
                    "taskId", taskId,
                    "availableMemory", memoryPoolManager.getTotalAvailableMemory()
            ));
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "error", "Failed to release some resources",
                        "taskId", taskId
                ));
    }

    /**
     * Release a specific resource.
     * 
     * Path: /api/resources/{resourceId}
     */
    @DeleteMapping("/{resourceId}")
    public ResponseEntity<Map<String, Object>> releaseResource(
            @PathVariable String resourceId) {
        
        boolean released = resourceAllocatorService.releaseResource(resourceId);
        
        if (released) {
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Resource released successfully",
                    "resourceId", resourceId,
                    "availableMemory", memoryPoolManager.getTotalAvailableMemory()
            ));
        }

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", "Resource not found", "resourceId", resourceId));
    }

    /**
     * Get resource details.
     * 
     * Path: /api/resources/{resourceId}
     */
    @GetMapping("/{resourceId}")
    public ResponseEntity<Map<String, Object>> getResource(
            @PathVariable String resourceId) {
        
        Resource resource = resourceAllocatorService.getResource(resourceId);
        
        if (resource == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Resource not found", "resourceId", resourceId));
        }

        return ResponseEntity.ok(Map.of(
                "success", true,
                "resource", resource
        ));
    }

    /**
     * Get all resources for a task.
     * 
     * Path: /api/resources/task/{taskId}
     */
    @GetMapping("/task/{taskId}")
    public ResponseEntity<Map<String, Object>> getTaskResources(
            @PathVariable String taskId) {
        
        List<Resource> resources = resourceAllocatorService.getTaskResources(taskId);
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "taskId", taskId,
                "resources", resources,
                "count", resources.size()
        ));
    }

    /**
     * Get memory pool statistics.
     * 
     * Path: /api/resources/stats/memory
     */
    @GetMapping("/stats/memory")
    public ResponseEntity<Map<String, Object>> getMemoryStats() {
        MemoryPoolManager.MemoryPoolStats stats = resourceAllocatorService.getMemoryStats();
        boolean isFragmented = resourceAllocatorService.isMemoryFragmented();
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "stats", stats,
                "isFragmented", isFragmented,
                "fragmentationThreshold", "30%"
        ));
    }

    /**
     * Get full allocation report.
     * 
     * Path: /api/resources/report/allocation
     */
    @GetMapping("/report/allocation")
    public ResponseEntity<Map<String, Object>> getAllocationReport() {
        ResourceAllocatorService.AllocationReport report = 
                resourceAllocatorService.getAllocationReport();
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "report", report,
                "memoryBlocks", report.memoryBlocks
        ));
    }

    /**
     * Trigger defragmentation (maintenance operation).
     * 
     * Path: /api/resources/maintenance/defragment
     */
    @PostMapping("/maintenance/defragment")
    public ResponseEntity<Map<String, Object>> defragmentMemory() {
        MemoryPoolManager.MemoryPoolStats before = resourceAllocatorService.getMemoryStats();
        
        resourceAllocatorService.defragmentMemory();
        
        MemoryPoolManager.MemoryPoolStats after = resourceAllocatorService.getMemoryStats();
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Defragmentation completed",
                "beforeFragmentation", before.fragmentationPercentage,
                "afterFragmentation", after.fragmentationPercentage,
                "improvementPercentage", before.fragmentationPercentage - after.fragmentationPercentage
        ));
    }

    /**
     * Get health check endpoint.
     * 
     * Path: /api/resources/health
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        MemoryPoolManager.MemoryPoolStats stats = resourceAllocatorService.getMemoryStats();
        boolean isHealthy = !resourceAllocatorService.isMemoryFragmented() && 
                           stats.availableMemory > 0;
        
        return ResponseEntity.ok(Map.of(
                "status", isHealthy ? "HEALTHY" : "WARNING",
                "allocatedResources", resourceAllocatorService.getTotalAllocatedResources(),
                "availableMemory", stats.availableMemory,
                "totalMemory", stats.totalMemory,
                "fragmentationPercentage", String.format("%.2f%%", stats.fragmentationPercentage)
        ));
    }

    /**
     * Inner class for allocation request DTO.
     */
    @SuppressWarnings("unused")
    public static class AllocationRequest {
        private String taskId;
        private int requiredMemory;

        // Getters and Setters
        public String getTaskId() {
            return taskId;
        }

        public void setTaskId(String taskId) {
            this.taskId = taskId;
        }

        public int getRequiredMemory() {
            return requiredMemory;
        }

        public void setRequiredMemory(int requiredMemory) {
            this.requiredMemory = requiredMemory;
        }
    }
}
