from fastapi import FastAPI, HTTPException

app = FastAPI()

@app.get("/")
def root():
    return {"hello", "world"}


@app.get("/health")
def healthCheck():
    return True