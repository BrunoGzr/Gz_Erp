import string
from time import timezone
import pika
import logging
import os
from datetime import datetime, timezone
from dotenv import load_dotenv
import hashlib, hmac, json, time



load_dotenv()
rabbitmqURL= os.getenv("RABBITMQ_URL")

