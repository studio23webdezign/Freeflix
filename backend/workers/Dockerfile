FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PYTHONPATH=/app/backend/workers

WORKDIR /app
COPY backend/workers /app/backend/workers

RUN useradd --system --uid 10001 --create-home freeflix \
    && chown -R freeflix:freeflix /app
USER freeflix

CMD ["python", "-m", "freeflix_scanner.worker_main"]
