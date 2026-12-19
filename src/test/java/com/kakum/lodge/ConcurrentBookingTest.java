package com.kakum.lodge;

import com.kakum.lodge.dto.CreateBookingRequest;
import com.kakum.lodge.exception.ConflictException;
import com.kakum.lodge.repository.BookingRepository;
import com.kakum.lodge.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ConcurrentBookingTest {

    private static final int THREADS = 20;

    private static final CreateBookingRequest REQUEST = new CreateBookingRequest(
            LocalDate.of(2027, 1, 8), LocalDate.of(2027, 1, 11), 2, "Nana Asante", "0277001122");

    @Autowired
    private BookingService service;

    @Autowired
    private BookingRepository bookings;

    // Starts all threads at the same moment and collects each outcome (a result or an exception).
    private List<Object> runInParallel(IntFunction<Object> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            CountDownLatch ready = new CountDownLatch(THREADS);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Object>> futures = new ArrayList<>();

            for (int i = 0; i < THREADS; i++) {
                int n = i;
                Callable<Object> job = () -> {
                    ready.countDown();
                    go.await();
                    try {
                        return task.apply(n);
                    } catch (Exception e) {
                        return e;
                    }
                };
                futures.add(pool.submit(job));
            }

            ready.await();
            go.countDown();

            List<Object> outcomes = new ArrayList<>();
            for (Future<Object> f : futures) {
                outcomes.add(f.get(10, TimeUnit.SECONDS));
            }
            return outcomes;
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void identicalRequestsAtTheSameMomentCreateExactlyOneBooking() throws Exception {
        List<Object> outcomes = runInParallel(i -> service.book(3L, "same-key", REQUEST));

        List<BookingService.BookingResult> results = outcomes.stream()
                .filter(o -> o instanceof BookingService.BookingResult)
                .map(o -> (BookingService.BookingResult) o).toList();

        assertThat(results).hasSize(THREADS);                                         // nobody failed
        assertThat(results.stream().filter(r -> !r.replayed()).count()).isEqualTo(1); // one created it
        assertThat(results.stream().map(r -> r.booking().id()).distinct().count()).isEqualTo(1);
        assertThat(bookings.findByCabinId(3L)).hasSize(1);
    }

    @Test
    void differentGuestsRacingForTheSameDatesGetExactlyOneBooking() throws Exception {
        List<Object> outcomes = runInParallel(i -> service.book(3L, "key-" + i, REQUEST));

        List<Object> successes = outcomes.stream()
                .filter(o -> o instanceof BookingService.BookingResult).toList();
        List<ConflictException> conflicts = outcomes.stream()
                .filter(o -> o instanceof ConflictException)
                .map(o -> (ConflictException) o).toList();

        assertThat(successes).hasSize(1);
        assertThat(conflicts).hasSize(THREADS - 1);
        assertThat(conflicts).allMatch(c -> c.getCode().equals("CABIN_UNAVAILABLE"));
        assertThat(bookings.findByCabinId(3L)).hasSize(1);
    }
}