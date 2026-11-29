# Part C performance results

Results of the performance experiments for projects, categories and todos. Each class grows
the number of stored objects from 1 to 10000 and, at each step, times 100 add, update or
delete requests while sampling CPU use and free memory.

## Run environment

- Dell XPS 15 7590: Intel i7-9750H (12 threads), 15 GB RAM
- Ubuntu 22.04.5 LTS, OpenJDK 21.0.13, Maven 3.6.3
- Run on 2026-11-29. The server was restarted before each class so every run started from the
  default data.

## Files

| File | Contents |
|---|---|
| `project_add.csv`, `project_update.csv`, `project_delete.csv` | `ProjectPerformanceTest` results |
| `category_add.csv`, `category_update.csv`, `category_delete.csv` | `CategoryPerformanceTest` results |
| `todo_add_shahzoab.csv`, `todo_update_shahzoab.csv`, `todo_delete_shahzoab.csv` | `TodoPerformanceTest` results: Yessine's todo sweep repeated on this machine, so all three entities can be compared on the same hardware |
| `vmstat_project.log`, `vmstat_category.log`, `vmstat_todo_shahzoab.log` | OS-level CPU, memory and swap use, recorded with `vmstat -t 1` while each class ran |
| `raw/vmstat_*_untrimmed.log` | The original vmstat logs, before trimming |

Each CSV row is one population size (`objectCount`). The columns give the time taken to
reach that size (`setupMillis`), the time since the experiment started, the mean, median,
95th-percentile and maximum request time in ms, and the average and peak CPU % and the average
and minimum free memory in MB during those 100 requests.

## vmstat logs

The logs in this folder are trimmed to the Maven run window: each one ends at the last sample
at or before Maven's "Finished at" time. `raw/` holds the originals. Only the project log
lost rows (about 56 s of idle samples recorded after Maven finished); the category and todo logs
were already inside the window, so their raw copies are identical.

The first data row of each log is vmstat's average since boot, not a live sample. vmstat also
repeats its two header lines every so often during a log.

Note for comparisons: the machine swapped during the project run (`so` up to about 4 MB/s)
and the category run (one burst of about 31 MB/s), but not during the todo run.

## Re-running a class

1. Start the server: `java -jar runTodoManagerRestAPI-1.5.5.jar`
2. Run one class: `mvn test -Dtest=<Class> -DexcludedGroups=`
   (for example `-Dtest=ProjectPerformanceTest`).

The CSVs are written to `target/performance/`. A normal `mvn test` skips the performance
tests, because `pom.xml` sets `excludedGroups` to `performance`; the empty
`-DexcludedGroups=` above turns them back on. Restart the server before each class.
