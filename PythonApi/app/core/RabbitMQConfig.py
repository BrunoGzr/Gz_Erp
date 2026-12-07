import time
import threading
from pika import URLParameters, channel, Connection
from multiprocessing import connection
import pika
import os, json, logging
from dotenv import load_dotenv
from ..services.AuthenticationService import createSignIn

load_dotenv()

rabbitmqURL= os.getenv("RABBITMQ_URL")

logging.basicConfig(level=logging.INFO)

user = os.environ.get("RABBITMQ_USER")

password = os.environ.get("RABBITMQ_PASS")

credentials = pika.PlainCredentials(user,password)

params = pika.URLParameters(rabbitmqURL)
params.heartbeat = 30
params.blocked_connection_timeout = 300
params.client_properties = {"Python-Worker": "1"}
logger = logging.getLogger(__name__)


def publishResult(result: dict, exchangeName: str, RoutingKeyName: str, connection, maxRetries: int = 5):

    bodyBytes = json.dumps(result,separators=(",",":")).encode("utf-8")
    signCreated = createSignIn(bodyBytes)

    headerTime = os.environ.get("HEADER_TIME_NAME")
    headerSign = os.environ.get("HEADER_SIGN_NAME")

    
    properties = pika.BasicProperties(
                content_type="application/json",
                delivery_mode=2,
                headers={
                    headerTime: signCreated["timestamp"],
                    headerSign: signCreated["sign"]
                }
            )
    
    channel = None

    for attempt in range(1, maxRetries + 1 ):
        try:

            channel = connection.channel()

            channel.basic_publish(
                exchange=exchangeName,
                routing_key=RoutingKeyName,
                body=bodyBytes,
                properties=properties
            )
            logger.info(f"Publish Successfull in {exchangeName}/{RoutingKeyName} ")
            return
        
        except Exception as e:
            logger.warning(f"Failed to publish in {exchangeName}/{RoutingKeyName}, attempt number: {attempt}, reason: {e}")
            
            if attempt == maxRetries:
                logger.error(f"All tries failed, Giving up.")
                raise
            
            time.sleep(2** attempt)

        finally:
            if channel and channel.is_open:
                channel.close()



def main():
    parado = threading.Event()

    connection = pika.Connection(
        params,
        on_close_callback=lambda conn, reason : parado.set(),
    )
    channel = connection.channel()

    def processando(ch, method, props, body):
        print("deu certo irmão, yeyy, tua mensagem foi: " + body.decode("utf-8"))
        publishResult({"result": "result"}, "products", "products.sync.response", connection)
        ch.basic_ack(method.delivery_tag)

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





