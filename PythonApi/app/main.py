import os
import time
from dotenv import load_dotenv

os.environ['TZ']='UTC'

if hasattr(time):
    time.tzset()


import core/RabbitMQConfig as config



