# Payment Assessment — Local Infra (Docker Compose)

This folder contains a ready-to-run Docker Compose stack for:
- MongoDB (two separate instances): `mongo-payment` (port 27017), `mongo-notification` (port 27018)
- Redis: `redis` (port 6379)
- Apache Kafka 3.x + Zookeeper (ports 9092 for host, 29092 for internal)
- Kafka UI (port 8085)

## Prerequisites
- Docker Desktop installed and running.

## Start
```bash
docker compose up -d
docker compose ps
```

Wait ~20–40 seconds for Kafka to become healthy (watch logs):
```bash
docker logs -f kafka
```

## Quick Connectivity Checks

### MongoDB (Payment)
```bash
docker exec -it mongo-payment mongosh --quiet --eval "db.runCommand({ ping: 1 })"
```

### MongoDB (Notification)
```bash
docker exec -it mongo-notification mongosh --quiet --eval "db.runCommand({ ping: 1 })"
```

Expected output for both:
```json
{ "ok" : 1 }
```

### Redis
```bash
docker exec -it redis redis-cli ping
```
Expected:
```
PONG
```

### Kafka — create topic, produce & consume

Create a topic:
```bash
docker exec -it kafka kafka-topics --bootstrap-server localhost:9092 --create --topic test-topic --partitions 1 --replication-factor 1
```

List topics:
```bash
docker exec -it kafka kafka-topics --bootstrap-server localhost:9092 --list
```

Produce (type a few messages, then Ctrl+C):
```bash
docker exec -it kafka kafka-console-producer --bootstrap-server localhost:9092 --topic test-topic
```

Consume (see messages, then Ctrl+C):
```bash
docker exec -it kafka kafka-console-consumer --bootstrap-server localhost:9092 --topic test-topic --from-beginning
```

### Kafka UI
Open your browser: http://localhost:8085

You should see cluster **local** and topics.

## Stop & Clean
Stop the stack:
```bash
docker compose down
```

Also remove persisted data (careful — deletes DBs):
```bash
docker compose down -v
```
