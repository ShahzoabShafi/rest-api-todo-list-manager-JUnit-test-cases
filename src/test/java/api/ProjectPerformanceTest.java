package api;

import io.restassured.response.Response;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Dynamic analysis of the /projects endpoints: for a growing number of projects already stored,
 * measures the time of POST (add), POST /:id (update) and DELETE /:id (delete) together with
 * CPU use and free memory. BaseApiTest saves and restores the system state around each test.
 */
@Tag("performance")
class ProjectPerformanceTest extends BaseApiTest {

    private static final String ENTITY = "project";
    private static final int[] OBJECT_COUNTS = {
            1, 5, 10, 50, 75, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000,
            2000, 3000, 4000, 5000, 6000, 7000, 8000, 9000, 10000};
    private static final int OPERATIONS_PER_MEASUREMENT = 100;
    private static final int WARM_UP_REQUESTS = 300;
    private static final int STATUS_OK = 200;
    private static final int STATUS_CREATED = 201;

    private final PerformanceRecorder recorder = new PerformanceRecorder();
    private final List<String> storedProjectIds = new ArrayList<>();
    private long experimentStartNanos;
    private long lastSetupMillis;

    @Test
    void addProjectTimeAsNumberOfProjectsGrows() {
        runExperiment("add", targetCount -> {
            populateTo(targetCount);
            return measure("add", targetCount, STATUS_CREATED,
                    iteration -> api.postJson("/projects", RandomProjectData.projectPayload()),
                    response -> storedProjectIds.add(response.jsonPath().getString("id")));
        });
        report("project_add.csv");
    }

    @Test
    void updateProjectTimeAsNumberOfProjectsGrows() {
        runExperiment("update", targetCount -> {
            populateTo(targetCount);
            List<String> targets = new ArrayList<>(storedProjectIds);
            return measure("update", targetCount, STATUS_OK,
                    iteration -> api.postJson("/projects/" + targets.get(iteration % targets.size()),
                            RandomProjectData.projectPayload()),
                    response -> { });
        });
        report("project_update.csv");
    }

    @Test
    void deleteProjectTimeAsNumberOfProjectsGrows() {
        runExperiment("delete", targetCount -> {
            populateTo(targetCount + OPERATIONS_PER_MEASUREMENT);
            List<String> victims = new ArrayList<>(storedProjectIds.subList(0, OPERATIONS_PER_MEASUREMENT));
            Measurement measurement = measure("delete", targetCount, STATUS_OK,
                    iteration -> api.delete("/projects/" + victims.get(iteration)),
                    response -> { });
            storedProjectIds.removeAll(victims);
            return measurement;
        });
        report("project_delete.csv");
    }

    private void runExperiment(String operation, IntFunction<Measurement> measureAt) {
        System.out.println("    experiment: " + operation);
        warmUp();
        experimentStartNanos = System.nanoTime();
        for (int targetCount : OBJECT_COUNTS) {
            recorder.record(measureAt.apply(targetCount));
        }
    }

    private void report(String fileName) {
        Path file = recorder.writeCsv(fileName);
        System.out.println("    results written to " + file.toAbsolutePath());
    }

    private void warmUp() {
        for (int i = 0; i < WARM_UP_REQUESTS; i++) {
            String id = api.createProject(RandomProjectData.title());
            api.delete("/projects/" + id);
        }
    }

    private void populateTo(int targetCount) {
        long start = System.nanoTime();
        adjustPopulation(targetCount);
        lastSetupMillis = nanosToMillis(System.nanoTime() - start);
    }

    private void adjustPopulation(int targetCount) {
        while (storedProjectIds.size() < targetCount) {
            Response response = api.postJson("/projects", RandomProjectData.projectPayload());
            assertEquals(STATUS_CREATED, response.getStatusCode(), "populate status code");
            storedProjectIds.add(response.jsonPath().getString("id"));
        }
        while (storedProjectIds.size() > targetCount) {
            String id = storedProjectIds.remove(storedProjectIds.size() - 1);
            api.delete("/projects/" + id);
        }
    }

    private Measurement measure(String operation, int objectCount, int expectedStatus,
                                IntFunction<Response> request, Consumer<Response> afterEachRequest) {
        List<Double> durations = new ArrayList<>();
        ResourceSampler sampler = new ResourceSampler();
        sampler.start();
        ResourceUsage usage;
        try {
            for (int i = 0; i < OPERATIONS_PER_MEASUREMENT; i++) {
                long start = System.nanoTime();
                Response response = request.apply(i);
                durations.add((System.nanoTime() - start) / 1_000_000.0);
                assertEquals(expectedStatus, response.getStatusCode(), operation + " status code");
                afterEachRequest.accept(response);
            }
        } finally {
            usage = sampler.stop();
        }
        return new Measurement(ENTITY, operation, objectCount, lastSetupMillis,
                nanosToMillis(System.nanoTime() - experimentStartNanos), durations, usage);
    }

    private long nanosToMillis(long nanos) {
        return nanos / 1_000_000L;
    }
}
