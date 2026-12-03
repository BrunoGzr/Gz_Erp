from cmath import sin
from email import message
from typing_extensions import Type, Dict
import os, string
import hashlib, hmac, json, time
from datetime import datetime, timezone, timedelta
from dotenv import load_dotenv

load_dotenv()
TIMESTAMP_FORMAT = "%Y-%m-%dT%H:%M:%S.%f"

maxTolerance = timedelta(5)

def loadHmacKey() -> bytes:

    raw = os.environ.get("JAVA_SIGNATURE")

    if not raw:
        raise RuntimeError("Java Signature not in .env variables.")

    return raw.encode("utf-8")

key = loadHmacKey()


def generateTimestamp() -> str:
    return datetime.now(timezone.utc).strftime(TIMESTAMP_FORMAT)

def createSignIn(payload: str | bytes, receivedTime: str | None = None) -> dict:

    timestamp = generateTimestamp() if receivedTime is None else receivedTime

    if not isinstance(payload,(str,bytes)):
        raise TypeError("Error in payload, type not suported")

    if isinstance(payload, str):
        payload = payload.encode("utf-8")
    
    message = timestamp.encode("utf-8") + b"." + payload

    signature = hmac.new(
        key,
        message,
        hashlib.sha256
    ).hexdigest()

    return {
        "timestamp": timestamp,
        "sign": signature 
    }

def checkSign(payload: str | bytes, receivedSign: str, timeCreated: str) -> bool:

    if not timeCreated or not receivedSign or not payload:
        return False

    if not isinstance(payload, (str,bytes)):
        raise TypeError(f"Invalid Payload type, waiting for byte or string, received : {type(payload).__name__}")

    if isinstance(payload,str):
        payload = payload.encode('utf-8')

    try:
        formatedTime = datetime.strptime(timeCreated, "%Y-%m-%dT%H:%M:S%.%f") \
            .replace(tzinfo=timezone.utc)    
    except ValueError:
        return False
    
    if abs(datetime.now(timezone.utc) - formatedTime) > maxTolerance :
        return False

    actualSign = createSignIn(payload, timeCreated)

    return hmac.compare_digest(actualSign["sign"], receivedSign)
    

