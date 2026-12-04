"""Long-running worker entrypoint for Render or another container host."""
import logging
import os
import signal
import time

from .repository import SupabaseWorkerRepository
from .worker import ScanWorker


logging.basicConfig(
    level=os.environ.get("FREEFLIX_LOG_LEVEL", "INFO").upper(),
    format="%(asctime)s %(levelname)s freeflix-worker %(message)s",
)
logger = logging.getLogger("freeflix.worker")
_shutdown = False


def _stop(_signum, _frame):
    global _shutdown
    _shutdown = True


def build_worker():
    repository = SupabaseWorkerRepository(
        timeout=int(os.environ.get("FREEFLIX_SUPABASE_TIMEOUT_SECONDS", "20"))
    )
    # No production connector is registered until a source is explicitly
    # qualified and enabled. An empty registry is intentionally fail-closed.
    return ScanWorker(
        repository=repository,
        connectors={},
        persist_titles=repository.persist_titles,
        batch_size=int(os.environ.get("FREEFLIX_WORKER_BATCH_SIZE", "2")),
        lease_seconds=int(os.environ.get("FREEFLIX_WORKER_LEASE_SECONDS", "300")),
    )


def main():
    signal.signal(signal.SIGTERM, _stop)
    signal.signal(signal.SIGINT, _stop)
    poll_seconds = max(5, int(os.environ.get("FREEFLIX_WORKER_POLL_SECONDS", "20")))
    worker = build_worker()
    logger.info("worker_started poll_seconds=%s", poll_seconds)

    while not _shutdown:
        try:
            result = worker.run_once()
            if result["claimed"]:
                logger.info(
                    "scan_batch claimed=%d completed=%d retrying=%d claim_lost=%d",
                    result["claimed"],
                    result["completed"],
                    result["retrying"],
                    result["claim_lost"],
                )
        except Exception as exc:
            # Do not log exception messages: provider/HTTP errors may contain
            # URLs, credentials, or other sensitive request details.
            logger.error("worker_cycle_failed error_type=%s", type(exc).__name__)
        for _ in range(poll_seconds):
            if _shutdown:
                break
            time.sleep(1)

    logger.info("worker_stopped")


if __name__ == "__main__":
    main()
