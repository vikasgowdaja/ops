# Day 1 — System-Level Logic & Memory Mastery (C Focus)

## How to use these files

Each `.c` file follows a **3-stage progression**:

| Stage | What you do |
|-------|------------|
| STAGE 1 — Starter | Run as-is; observe the scaffold output |
| STAGE 2 — Build   | Fill every `/* TODO */` block in order |
| STAGE 3 — Complete | Uncomment the STAGE 3 sections; run again |

> Compile any file with:  `gcc -Wall -o out <filename>.c && ./out`
> For threading:          `gcc -Wall -pthread -o out <filename>.c && ./out`

---

## Sessions

| File | Session | Topic |
|------|---------|-------|
| `s1_stack_vs_heap.c`      | 1 | Stack vs Heap, pointer arithmetic |
| `s1_function_pointers.c`  | 1 | Callbacks & State Machines |
| `s2_avl_tree.c`           | 2 | Self-Balancing AVL Tree |
| `s2_thread_safe_queue.c`  | 2 | Thread-Safe Queue (pthreads) |
| `s3_bit_hacks.c`          | 3 | Bit manipulation tricks |
| `s3_struct_alignment.c`   | 3 | Structure padding & cache |
| `s4_custom_malloc.c`      | 4 | Custom malloc simulator (lab) |
