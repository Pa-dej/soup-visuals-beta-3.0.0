package padej.soup.base.util.particle;

import padej.soup.base.util.spatial.BlockCollisionGrid;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Predicate;

public class ParticleUpdateExecutor {
    private static final int THREAD_COUNT = Math.max(2, Runtime.getRuntime().availableProcessors() / 2);
    private static final ExecutorService executor = Executors.newFixedThreadPool(
            THREAD_COUNT,
            r -> {
                Thread thread = new Thread(r);
                thread.setName("ParticleUpdate-" + thread.getId());
                thread.setDaemon(true);
                return thread;
            }
    );

    public static <T extends AbstractParticle> List<T> updateParticles(List<T> particles, long currentTime, Predicate<T> isVisible) {
        return updateParticles(particles, currentTime, isVisible, null);
    }

    public static <T extends AbstractParticle> List<T> updateParticles(List<T> particles, long currentTime, Predicate<T> isVisible, BlockCollisionGrid collisionGrid) {
        if (particles.isEmpty()) {
            return new ArrayList<>();
        }

        if (particles.size() < 50) {
            List<T> toRemove = new ArrayList<>();
            for (T particle : particles) {
                if (particle.update(currentTime, isVisible.test(particle), collisionGrid)) {
                    toRemove.add(particle);
                }
            }
            return toRemove;
        }

        int chunkSize = Math.max(1, particles.size() / THREAD_COUNT);
        List<Future<List<T>>> futures = new ArrayList<>();

        for (int i = 0; i < particles.size(); i += chunkSize) {
            final int start = i;
            final int end = Math.min(i + chunkSize, particles.size());

            futures.add(executor.submit(() -> {
                List<T> toRemove = new ArrayList<>();
                for (int j = start; j < end; j++) {
                    T particle = particles.get(j);
                    if (particle.update(currentTime, isVisible.test(particle), collisionGrid)) {
                        toRemove.add(particle);
                    }
                }
                return toRemove;
            }));
        }

        List<T> toRemove = new ArrayList<>();
        for (Future<List<T>> future : futures) {
            try {
                toRemove.addAll(future.get());
            } catch (InterruptedException | ExecutionException e) {
                e.printStackTrace();
            }
        }

        return toRemove;
    }

    public static void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(1, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
        }
    }
}
