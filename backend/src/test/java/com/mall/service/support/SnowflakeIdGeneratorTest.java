package com.mall.service.support;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SnowflakeIdGeneratorTest {

    @Test
    void generatesUniqueIdsSequentially() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1);
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        for (int i = 0; i < 100_000; i++) {
            ids.add(generator.nextId());
        }
        assertThat(ids).hasSize(100_000);
    }

    @Test
    void generatesUniqueIdsAcrossThreads() throws InterruptedException {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(1);
        int threads = 8;
        int perThread = 10_000;
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);

        for (int t = 0; t < threads; t++) {
            pool.submit(() -> {
                try {
                    for (int i = 0; i < perThread; i++) {
                        ids.add(generator.nextId());
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertThat(latch.await(30, TimeUnit.SECONDS)).isTrue();
        pool.shutdown();
        assertThat(ids).hasSize(threads * perThread);
    }

    @Test
    void idsAreMonotonicallyIncreasingWithinSingleThread() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(2);
        long previous = generator.nextId();
        for (int i = 0; i < 10_000; i++) {
            long current = generator.nextId();
            assertThat(current).isGreaterThan(previous);
            previous = current;
        }
    }

    @Test
    void differentWorkerIdsProduceDifferentIds() {
        SnowflakeIdGenerator g1 = new SnowflakeIdGenerator(1);
        SnowflakeIdGenerator g2 = new SnowflakeIdGenerator(2);
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        for (int i = 0; i < 1000; i++) {
            ids.add(g1.nextId());
            ids.add(g2.nextId());
        }
        assertThat(ids).hasSize(2000);
    }

    @Test
    void rejectsInvalidWorkerId() {
        assertThatThrownBy(() -> new SnowflakeIdGenerator(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SnowflakeIdGenerator(1024))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
