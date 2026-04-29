/*
 * ============================================================
 *  SESSION 2 — Thread-Safe Queue
 *  File: s2_thread_safe_queue.c
 *
 *  Concept Goal
 *  ────────────
 *  A plain queue breaks when multiple threads push/pop at the
 *  same time (race condition).  A mutex lock ensures only one
 *  thread modifies the queue at any instant.
 *
 *  3-Stage Progression
 *  ───────────────────
 *  STAGE 1  Single-threaded queue — push/pop, print
 *  STAGE 2  Add mutex lock — make it thread-safe
 *  STAGE 3  Producer/Consumer simulation with pthreads
 *
 *  Compile
 *  ───────
 *  gcc -Wall -pthread -o s2q s2_thread_safe_queue.c && ./s2q
 * ============================================================
 */

#include <stdio.h>
#include <stdlib.h>
#include <pthread.h>
#include <unistd.h>   /* sleep() */

#define MAX_SIZE 10

/* ─────────────────────────────────────────
 *  Queue data structure
 * ───────────────────────────────────────── */
typedef struct {
    int  data[MAX_SIZE];
    int  head;       /* index of next item to dequeue */
    int  tail;       /* index where next item is enqueued */
    int  count;      /* current number of items */
    pthread_mutex_t lock;    /* Stage 2: protects head/tail/count */
    pthread_cond_t  not_empty; /* Stage 3: signals consumer         */
    pthread_cond_t  not_full;  /* Stage 3: signals producer         */
} Queue;

/* ════════════════════════════════════════
 *  STAGE 1 — Basic Queue (no threads)
 *
 *  Fill the TODO blocks to implement push and pop.
 *
 *  Expected output (Stage 1):
 *
 *  Pushed: 1 2 3 4 5
 *  Popped: 1
 *  Popped: 2
 *  Queue count: 3
 * ════════════════════════════════════════ */

void queue_init(Queue *q)
{
    q->head  = 0;
    q->tail  = 0;
    q->count = 0;
    pthread_mutex_init(&q->lock,      NULL);
    pthread_cond_init (&q->not_empty, NULL);
    pthread_cond_init (&q->not_full,  NULL);
}

/* Returns 1 on success, 0 if full */
int queue_push(Queue *q, int value)
{
    if (q->count == MAX_SIZE) return 0;  /* full */

    /* TODO ← store value at q->data[q->tail]         */
    /* TODO ← advance tail: q->tail = (q->tail+1) % MAX_SIZE */
    /* TODO ← increment q->count                       */

    (void)value; /* remove when done */
    return 1;
}

/* Returns 1 on success, 0 if empty */
int queue_pop(Queue *q, int *out)
{
    if (q->count == 0) return 0;  /* empty */

    /* TODO ← read q->data[q->head] into *out          */
    /* TODO ← advance head: q->head = (q->head+1) % MAX_SIZE */
    /* TODO ← decrement q->count                        */

    (void)out;  /* remove when done */
    return 1;
}

/* ════════════════════════════════════════
 *  STAGE 2 — Thread-Safe Wrappers
 *
 *  Wrap push/pop with mutex lock/unlock.
 *  Call these instead of queue_push/queue_pop
 *  in Stage 3.
 *
 *  Key idea:
 *    lock   → modify shared data → unlock
 *    If thread B calls lock() while thread A holds it,
 *    B BLOCKS until A calls unlock().
 *
 *  Expected output (Stage 2): same as Stage 1
 *  (single-threaded use, but now thread-safe)
 * ════════════════════════════════════════ */

int safe_push(Queue *q, int value)
{
    /* TODO ← pthread_mutex_lock(&q->lock);   */
    int result = queue_push(q, value);
    /* TODO ← pthread_mutex_unlock(&q->lock); */
    return result;
}

int safe_pop(Queue *q, int *out)
{
    /* TODO ← pthread_mutex_lock(&q->lock);   */
    int result = queue_pop(q, out);
    /* TODO ← pthread_mutex_unlock(&q->lock); */
    return result;
}

/* ════════════════════════════════════════
 *  STAGE 3 — Producer / Consumer
 *
 *  Two threads share one queue:
 *    Producer: pushes items 1..5 with a tiny delay
 *    Consumer: pops items as they arrive
 *
 *  Uses condition variables so the consumer
 *  SLEEPS when the queue is empty instead of busy-waiting.
 *
 *  Expected output (Stage 3, order may vary slightly):
 *
 *  [PRODUCER] pushed 1
 *  [CONSUMER] popped 1
 *  [PRODUCER] pushed 2
 *  [CONSUMER] popped 2
 *  ...
 *  [CONSUMER] done.
 *
 *  Uncomment the STAGE 3 block to activate.
 * ════════════════════════════════════════ */

/* ── STAGE 3: uncomment below ─────────────────────── */
/*
#define ITEMS 5

void *producer(void *arg)
{
    Queue *q = (Queue *)arg;
    for (int i = 1; i <= ITEMS; i++)
    {
        pthread_mutex_lock(&q->lock);

        // Wait if full
        while (q->count == MAX_SIZE)
            pthread_cond_wait(&q->not_full, &q->lock);

        queue_push(q, i);
        printf("[PRODUCER] pushed %d\n", i);

        pthread_cond_signal(&q->not_empty);  // wake consumer
        pthread_mutex_unlock(&q->lock);

        usleep(100000);  // 100 ms
    }
    return NULL;
}

void *consumer(void *arg)
{
    Queue *q = (Queue *)arg;
    for (int i = 0; i < ITEMS; i++)
    {
        pthread_mutex_lock(&q->lock);

        // Wait if empty
        while (q->count == 0)
            pthread_cond_wait(&q->not_empty, &q->lock);

        int val;
        queue_pop(q, &val);
        printf("[CONSUMER] popped %d\n", val);

        pthread_cond_signal(&q->not_full);   // wake producer
        pthread_mutex_unlock(&q->lock);
    }
    printf("[CONSUMER] done.\n");
    return NULL;
}
*/

/* ════════════════════════════════════════
 *  MAIN
 * ════════════════════════════════════════ */
int main(void)
{
    Queue q;
    queue_init(&q);

    /* ── Stage 1 ── */
    printf("=== STAGE 1: Single-Threaded Queue ===\n");
    printf("Pushing: ");
    for (int i = 1; i <= 5; i++) {
        queue_push(&q, i);
        printf("%d ", i);
    }
    printf("\n");

    int val;
    queue_pop(&q, &val); printf("Popped: %d\n", val);
    queue_pop(&q, &val); printf("Popped: %d\n", val);
    printf("Queue count: %d\n", q.count);

    /* Reset */
    q.head = q.tail = q.count = 0;

    /* ── Stage 2 ── */
    printf("\n=== STAGE 2: Safe Push/Pop ===\n");
    for (int i = 1; i <= 3; i++) safe_push(&q, i * 10);
    while (safe_pop(&q, &val)) printf("Safe popped: %d\n", val);

    /* ── Stage 3 ── */
    printf("\n=== STAGE 3: Producer / Consumer ===\n");
    printf("(Uncomment Stage 3 block and the code below)\n");
    /*
    pthread_t prod_thread, cons_thread;
    pthread_create(&prod_thread, NULL, producer, &q);
    pthread_create(&cons_thread, NULL, consumer, &q);
    pthread_join(prod_thread, NULL);
    pthread_join(cons_thread, NULL);
    */

    pthread_mutex_destroy(&q.lock);
    pthread_cond_destroy(&q.not_empty);
    pthread_cond_destroy(&q.not_full);
    return 0;
}
