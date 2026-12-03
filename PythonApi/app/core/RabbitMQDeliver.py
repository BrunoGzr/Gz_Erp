import threading
import json
from pika import URLParameters, channel
from multiprocessing import connection
import pika
import os
from dotenv import load_dotenv

load_dotenv()


