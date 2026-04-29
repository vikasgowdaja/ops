/*
 * ============================================================
 *  SESSION 4 — Mock Lab: Custom malloc Simulator
 *  File: s4_custom_malloc.c
 *
 *  Concept Goal
 *  ────────────
 *  Build a simplified malloc() / free() that manages a
 *  fixed-size memory pool — exactly what the OS does at
 *  the process level (sbrk/mmap).
 *
 *  This is the timed "screening" lab challenge.
 *  Target: complete all 3 stages in 2 hours.
 *
 *  3-Stage Progression
 *  ───────────────────
 *  STAGE 1  Initialise pool + my_malloc (First Fit)
 *           Expected: 3 successful allocs, 1 failure (pool full)
 *
 *  STAGE 2  my_free + coalescing adjacent free blocks
 *           Expected: after free, contiguous free blocks merge
 *
 *  STAGE 3  Fragmentation report + defragmentation (compaction)
 *           Expected: fragmentation % shown; defrag reduces it
 *
 *  Compile
 *  ───────
 *  gcc -Wall -o s4 s4_custom_malloc.c && ./s4
 * ============================================================
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>

/* ─────────────────────────────────────────
 *  Pool configuration
 * ───────────────────────────────────────── */
#define POOL_SIZE   256      /* total bytes in our fake heap     */
#define HEADER_SIZE sizeof(BlockHeader)

/* ─────────────────────────────────────────
 *  Block header — sits just before each
 *  user-visible allocation in the pool.
 *
 *  Pool layout:
 *
 *  ┌────────────┬──────────────────┬────────────┬──────────────────┐
 *  │  Header(1) │  user data (1)   │  Header(2) │  user data (2)   │  ...
 *  └────────────┴──────────────────┴────────────┴──────────────────┘
 *  ↑ pool[0]
 *
 *  'next' links all headers into a singly-linked free list.
 * ───────────────────────────────────────── */
typedef struct BlockHeader {
    size_t             size;    /* size of user data (NOT including header) */
    int                free;    /* 1 = free, 0 = allocated                  */
    struct BlockHeader *next;   /* next block in the pool                   */
} BlockHeader;

/* ─────────────────────────────────────────
 *  The pool — a static byte array.
 *  In a real allocator this would come from sbrk()/mmap().
 * ───────────────────────────────────────── */
static uint8_t pool[POOL_SIZE];
static BlockHeader *pool_start = NULL;

/* ════════════════════════════════════════
 *  STAGE 1 — Initialise + my_malloc
 *
 *  Step A: pool_init()
 *    Set up one giant free block spanning the whole pool.
 *
 *  Step B: my_malloc(size)
 *    Walk the free-list (First Fit):
 *    • Find the first free block big enough for 'size'
 *    • If it's much larger, SPLIT it into:
 *        [allocated block of 'size'] [new free block for remainder]
 *    • Mark it allocated, return pointer to user data
 *
 *  Expected output (Stage 1):
 *
 *  Pool initialised: 256 bytes, 1 free block.
 *  malloc(40)  → 0x...  OK
 *  malloc(40)  → 0x...  OK
 *  malloc(40)  → 0x...  OK
 *  malloc(200) → NULL   (not enough contiguous space)
 * ════════════════════════════════════════ */

void pool_init(void)
{
    pool_start = (BlockHeader *)pool;

    /* TODO ← set pool_start->size = POOL_SIZE - HEADER_SIZE */
    /* TODO ← set pool_start->free = 1                        */
    /* TODO ← set pool_start->next = NULL                     */

    printf("Pool initialised: %d bytes, 1 free block.\n", POOL_SIZE);
}

void *my_malloc(size_t size)
{
    BlockHeader *curr = pool_start;

    while (curr != NULL)
    {
        if (curr->free && curr->size >= size)
        {
            /* Split if remainder is large enough for a new header + at least 1 byte */
            if (curr->size >= size + HEADER_SIZE + 1)
            {
                /* TODO ← create a new header right after the allocated region:
                           BlockHeader *new_block = (BlockHeader *)((uint8_t *)(curr+1) + size);
                           new_block->size = curr->size - size - HEADER_SIZE;
                           new_block->free = 1;
                           new_block->next = curr->next;
                           curr->next = new_block;
                           curr->size = size;
                */
            }

            /* TODO ← mark curr->free = 0                     */
            /* TODO ← return pointer to user data: (curr + 1) */
        }
        curr = curr->next;
    }

    return NULL;   /* no block large enough */
}

/* ════════════════════════════════════════
 *  STAGE 2 — my_free + Coalescing
 *
 *  my_free(ptr):
 *    1. Find the header from the pointer: header = (BlockHeader*)ptr - 1
 *    2. Mark it free
 *    3. Walk the list: merge adjacent free blocks into one
 *       (if curr->free && curr->next->free → absorb next into curr)
 *
 *  Expected output (Stage 2):
 *
 *  After free(ptr1):
 *    Blocks: [FREE 40B] [ALLOC 40B] [ALLOC 40B] [FREE ?B]
 *  After free(ptr2):
 *    Blocks: [FREE 40B] [FREE 40B] [ALLOC 40B] [FREE ?B]
 *  After coalesce:
 *    Blocks: [FREE 88B] [ALLOC 40B] [FREE ?B]
 *            (40 + 8 header + 40 = 88 merged)
 * ════════════════════════════════════════ */

void my_free(void *ptr)
{
    if (ptr == NULL) return;

    /* TODO ← get header: BlockHeader *header = (BlockHeader *)ptr - 1; */
    /* TODO ← mark header->free = 1                                      */

    /* Coalesce: merge all adjacent free blocks */
    BlockHeader *curr = pool_start;
    while (curr != NULL && curr->next != NULL)
    {
        /* TODO ← if curr->free && curr->next->free:
                   curr->size += HEADER_SIZE + curr->next->size;
                   curr->next  = curr->next->next;
           else: curr = curr->next;
        */
        curr = curr->next; /* remove this when TODO is done */
    }
}

/* ════════════════════════════════════════
 *  VISUALISATION HELPER — print all blocks
 *  (provided — useful for debugging)
 *
 *  Example output:
 *  Block 0: [ALLOC  40B] @ 0x...
 *  Block 1: [FREE  168B] @ 0x...
 * ════════════════════════════════════════ */

void print_pool(void)
{
    BlockHeader *curr = pool_start;
    int idx = 0;
    printf("── Pool layout ──\n");
    while (curr != NULL)
    {
        printf("  Block %d: [%s %4zuB] @ %p\n",
               idx++,
               curr->free ? "FREE " : "ALLOC",
               curr->size,
               (void *)(curr + 1));
        curr = curr->next;
    }
    printf("─────────────────\n");
}

/* ════════════════════════════════════════
 *  STAGE 3 — Fragmentation Report + Defrag
 *
 *  Fragmentation = external fragmentation ratio:
 *    (total_free - largest_free_block) / total_free * 100%
 *
 *  Defragmentation = compaction:
 *    Copy all ALLOCATED blocks to the start of the pool,
 *    leaving one big free block at the end.
 *    (Requires updating all pointers — complex; here we
 *     demonstrate the concept with a fresh pool rebuild.)
 *
 *  Expected output (Stage 3):
 *
 *  Total free  = 168 B
 *  Largest free =  88 B
 *  Fragmentation = 47.6%   ← bad, lots of small holes
 *  After defrag: 1 free block of 168 B, fragmentation = 0%
 *
 *  Uncomment the Stage 3 block to activate.
 * ════════════════════════════════════════ */

/* ── STAGE 3: uncomment below ─────────────────────── */
/*
void fragmentation_report(void)
{
    size_t total_free   = 0;
    size_t largest_free = 0;
    BlockHeader *curr   = pool_start;

    while (curr != NULL)
    {
        if (curr->free)
        {
            total_free += curr->size;
            if (curr->size > largest_free) largest_free = curr->size;
        }
        curr = curr->next;
    }

    double frag = total_free == 0 ? 0.0
                : (double)(total_free - largest_free) / total_free * 100.0;

    printf("Total free   = %zu B\n", total_free);
    printf("Largest free = %zu B\n", largest_free);
    printf("Fragmentation = %.1f%%\n", frag);
}

// Simplified defrag: reinitialise pool (real defrag moves live objects)
void defrag(void)
{
    printf("\nDefragmenting... (reinitialise free space)\n");
    // In a real GC: scan live objects, copy them, update refs
    // Here: merge all free blocks (coalesce handles this)
    BlockHeader *curr = pool_start;
    while (curr != NULL && curr->next != NULL)
    {
        if (curr->free && curr->next->free)
        {
            curr->size += HEADER_SIZE + curr->next->size;
            curr->next  = curr->next->next;
        }
        else curr = curr->next;
    }
    printf("After defrag:\n");
    fragmentation_report();
}
*/

/* ════════════════════════════════════════
 *  MAIN
 * ════════════════════════════════════════ */
int main(void)
{
    /* ── Stage 1 ── */
    printf("=== STAGE 1: Init + malloc ===\n");
    pool_init();

    void *p1 = my_malloc(40);
    void *p2 = my_malloc(40);
    void *p3 = my_malloc(40);
    void *p4 = my_malloc(200);

    printf("malloc(40)  → %s\n", p1 ? "OK" : "NULL");
    printf("malloc(40)  → %s\n", p2 ? "OK" : "NULL");
    printf("malloc(40)  → %s\n", p3 ? "OK" : "NULL");
    printf("malloc(200) → %s  (should be NULL)\n", p4 ? "OK" : "NULL");
    print_pool();

    /* ── Stage 2 ── */
    printf("\n=== STAGE 2: Free + Coalesce ===\n");
    my_free(p1);
    printf("After free(p1):\n");
    print_pool();

    my_free(p2);
    printf("After free(p2) + coalesce:\n");
    print_pool();

    /* ── Stage 3 ── */
    printf("\n=== STAGE 3: Fragmentation Report ===\n");
    /* TODO ← call fragmentation_report() and defrag() after uncommenting */
    printf("(Uncomment Stage 3 block and call fragmentation_report / defrag)\n");

    return 0;
}
