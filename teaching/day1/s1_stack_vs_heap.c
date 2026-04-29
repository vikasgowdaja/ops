/*
 * ============================================================
 *  SESSION 1 — The Memory Blueprint
 *  File: s1_stack_vs_heap.c
 *
 *  Concept Goal
 *  ────────────
 *  Visualise WHERE variables live (Stack vs Heap) and HOW
 *  pointer arithmetic lets you walk through memory.
 *
 *  3-Stage Progression
 *  ───────────────────
 *  STAGE 1  Run as-is → observe the diagram output
 *  STAGE 2  Fill every TODO block (marked ← YOU WRITE THIS)
 *  STAGE 3  Uncomment STAGE 3 sections → full pointer walk demo
 *
 *  Compile
 *  ───────
 *  gcc -Wall -o s1 s1_stack_vs_heap.c && ./s1
 * ============================================================
 */

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

/* ──────────────────────────────────────────
 *  STAGE 1 — Scaffold
 *  Run NOW, before writing anything.
 *  Expected output (Stage 1):
 *
 *  ┌─────────────────────────────────────┐
 *  │           MEMORY LAYOUT             │
 *  ├─────────────────────────────────────┤
 *  │  HIGH ADDRESS  ↑ Stack grows DOWN   │
 *  │  [stack] local_a  @ 0x...           │
 *  │  [stack] local_b  @ 0x...           │
 *  │  LOW ADDRESS   ↑ Heap grows UP      │
 *  │  [heap]  heap_arr @ 0x...           │
 *  └─────────────────────────────────────┘
 * ────────────────────────────────────── */

void print_addresses()
{
    /* Stack variables — live inside this function's stack frame */
    int  local_a = 10;
    int  local_b = 20;

    /* Heap variable — lives until we call free() */
    int *heap_arr = (int *)malloc(5 * sizeof(int));

    printf("\n┌─────────────────────────────────────┐\n");
    printf("│           MEMORY LAYOUT             │\n");
    printf("├─────────────────────────────────────┤\n");
    printf("│  [stack] local_a  @ %p │\n", (void *)&local_a);
    printf("│  [stack] local_b  @ %p │\n", (void *)&local_b);
    printf("│  [heap]  heap_arr @ %p │\n", (void *)heap_arr);
    printf("└─────────────────────────────────────┘\n");
    printf("\nNotice: stack addresses are HIGHER than heap addresses.\n");
    printf("Stack frame offset (b - a) = %td bytes\n",
           (char *)&local_b - (char *)&local_a);

    free(heap_arr);   /* ← always free what you malloc */
}

/* ──────────────────────────────────────────
 *  STAGE 2 — Pointer Arithmetic
 *  Fill the TODOs below.
 *
 *  Expected output (Stage 2):
 *
 *  arr[0] = 10  @ 0x...+0
 *  arr[1] = 20  @ 0x...+4
 *  arr[2] = 30  @ 0x...+8
 *  arr[3] = 40  @ 0x...+12
 *  arr[4] = 50  @ 0x...+16
 *  Sum via pointer walk = 150
 * ────────────────────────────────────── */

void pointer_arithmetic_demo()
{
    int arr[] = {10, 20, 30, 40, 50};
    int n     = 5;
    int *ptr  = arr;   /* ptr points to arr[0] */
    int  sum  = 0;

    printf("\n── Pointer Arithmetic Walk ──\n");

    for (int i = 0; i < n; i++)
    {
        /* TODO ← print the value at *(ptr+i) and its byte offset from arr[0] */
        /* Hint: offset in bytes = i * sizeof(int)                             */
        /* printf("arr[%d] = %d  @ base+%zu\n", i, *(ptr + i), ...);          */

        /* TODO ← add *(ptr+i) to sum */
    }

    /* TODO ← print the sum */
    /* printf("Sum via pointer walk = %d\n", sum); */

    (void)sum; /* remove this line when you fill the TODOs */
}

/* ──────────────────────────────────────────
 *  STAGE 3 — Heap Growth Visualisation
 *  Uncomment the body when you reach Stage 3.
 *
 *  Expected output (Stage 3):
 *
 *  ── Heap Allocation Ladder ──
 *  alloc #0  → 0x...  (delta from prev: ----)
 *  alloc #1  → 0x...  (delta from prev: +32 bytes)
 *  alloc #2  → 0x...  (delta from prev: +32 bytes)
 *  ...
 *  Freed all allocations — no leaks.
 * ────────────────────────────────────── */

void heap_growth_demo()
{
/* ── STAGE 3: uncomment below ─────────────────────────────── */
/*
    #define ALLOCS 5
    void *ptrs[ALLOCS];
    void *prev = NULL;

    printf("\n── Heap Allocation Ladder ──\n");

    for (int i = 0; i < ALLOCS; i++)
    {
        ptrs[i] = malloc(32);
        if (prev == NULL)
            printf("alloc #%d  → %p  (delta: ----)\n", i, ptrs[i]);
        else
            printf("alloc #%d  → %p  (delta: +%td bytes)\n",
                   i, ptrs[i], (char *)ptrs[i] - (char *)prev);
        prev = ptrs[i];
    }

    for (int i = 0; i < ALLOCS; i++) free(ptrs[i]);
    printf("Freed all allocations — no leaks.\n");
*/
}

/* ──────────────────────────────────────────
 *  MAIN — runs all stages in order
 * ────────────────────────────────────── */
int main(void)
{
    printf("=== STAGE 1: Address Layout ===\n");
    print_addresses();

    printf("\n=== STAGE 2: Pointer Arithmetic ===\n");
    pointer_arithmetic_demo();

    printf("\n=== STAGE 3: Heap Growth ===\n");
    heap_growth_demo();

    return 0;
}
