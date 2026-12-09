FROM python:3.12-slim

WORKDIR /app
COPY server.py .

ENV PORT=8080 \
    HOST=0.0.0.0 \
    PYTHONUNBUFFERED=1 \
    ENABLE_TEST_RESET=true

EXPOSE 8080

HEALTHCHECK --interval=3s --timeout=2s --retries=20 \
  CMD python -c "import urllib.request,sys; sys.exit(0 if urllib.request.urlopen('http://localhost:8080/health').status == 200 else 1)"

CMD ["python", "server.py"]
