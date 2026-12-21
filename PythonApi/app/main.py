import os
import sys
import time
from pathlib import Path
from dotenv import load_dotenv

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from app.core.RabbitMQConfig import main as run_rabbitmq

def main():
    run_rabbitmq()


if __name__ == "__main__":
    main()






