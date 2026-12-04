"""Run one bounded FREEFLIX scan batch and exit (GitHub Actions runner)."""
import logging

from .worker_main import build_worker


logging.basicConfig(
    level="INFO",
    format="%(asctime)s %(levelname)s freeflix-worker %(message)s",
)


def main():
    worker = build_worker()
    result = worker.run_once()
    logging.info(
        "scan_batch claimed=%d completed=%d retrying=%d claim_lost=%d",
        result["claimed"],
        result["completed"],
        result["retrying"],
        result["claim_lost"],
    )


if __name__ == "__main__":
    main()
