import threading
from pika import URLParameters, channel
from multiprocessing import connection
import pika
import os
from dotenv import load_dotenv

load_dotenv()

rabbitmqURL= os.getenv("RABBITMQ_URL")

user = os.environ.get("RABBITMQ_USER")

password = os.environ.get("RABBITMQ_PASS")

credentials = pika.PlainCredentials(user,password)

params = pika.URLParameters(rabbitmqURL)
params.heartbeat = 30
params.blocked_connection_timeout = 300
params.client_properties = {"Python-Worker": "1"}

def processando(ch, method,props,body):
    print("deu certo irmão, yeyy, tua mensagem foi: " + body)
    ch.basic_ack(method.delivery_tag)


def main():
    parado = threading.Event()

    connection = pika.Connection(
        params,
        on_close_callback=lambda conn, reason : parado.set(),
    )
    channel = connection.channel()

    channel.basic_qos(prefetch_count=1)

    channel.basic_consume(
        queue=os.getenv("SYNC_QUEUE"),
        on_message_callback=processando,
        auto_ack=False
    )

    print("consumindo mensagems, control C para parar")

    try:
        parado.wait()
    except KeyboardInterrupt:
        connection.close()
    

if __name__ == "__main__":
    main()





