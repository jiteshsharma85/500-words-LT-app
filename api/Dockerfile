FROM python:3.14-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install -r requirements.txt
COPY main.py words.json database.py .
CMD ["fastapi", "run", "main.py", "--port", "8080"]