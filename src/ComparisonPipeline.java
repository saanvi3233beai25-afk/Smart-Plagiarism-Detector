import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Producer-consumer: one producer puts jobs in a BoundedBuffer, several workers process them. */
public class ComparisonPipeline {
    private static final int WORKERS = 3;
    private static final int BUFFER_SIZE = 5;

    /** Applies the task to every job in parallel. Result order is the same as job order. */
    public <T, R> List<R> process(List<? extends T> jobs, Function<? super T, ? extends R> task) {
        // An empty Optional is the "stop" signal for a worker
        BoundedBuffer<Optional<Integer>> buffer = new BoundedBuffer<>(BUFFER_SIZE);
        List<R> results = new ArrayList<>();
        jobs.forEach(job -> results.add(null));
        RuntimeException[] failure = new RuntimeException[1];

        List<Thread> threads = new ArrayList<>();
        for (int w = 0; w < WORKERS; w++) {
            threads.add(new Thread(() -> {
                try {
                    Optional<Integer> next;
                    while ((next = buffer.take()).isPresent()) {
                        int index = next.get();
                        try {
                            R result = task.apply(jobs.get(index));
                            synchronized (results) {
                                results.set(index, result);
                            }
                        } catch (RuntimeException e) {
                            synchronized (results) {
                                failure[0] = e;
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }, "compare-worker-" + w));
        }
        threads.add(new Thread(() -> {
            try {
                for (int i = 0; i < jobs.size(); i++) {
                    buffer.put(Optional.of(i));
                }
                for (int w = 0; w < WORKERS; w++) {
                    buffer.put(Optional.empty());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "compare-producer"));

        threads.forEach(Thread::start);
        try {
            for (Thread thread : threads) {
                thread.join();
            }
        } catch (InterruptedException e) {
            threads.forEach(Thread::interrupt);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Comparison was interrupted", e);
        }
        if (failure[0] != null) {
            throw failure[0];
        }
        return results;
    }
}
