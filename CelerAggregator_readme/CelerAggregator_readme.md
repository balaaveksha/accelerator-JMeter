# Celer Aggregator Backend Listener JMeter Setup

## Contents

- [Introduction](#introduction)
- [Prerequisites](#prerequisites)
- [Backend Listener JAR Setup](#backend-listener-jar-setup)
  - [Plugin](#plugin)
  - [Configure Backend Listener in JMeter GUI](#configure-backend-listener-in-jmeter-gui)
- [Visualization in Grafana](#visualization-in-grafana)

## Introduction

The Celer Aggregator acts as a backend listener that publishes sampler data to NATS. Telegraf then consumes these samples from NATS and forwards them to Influx DB. Finally, Grafana visualizes this data in real-time, providing a live view of system performance and status.

## Prerequisites
- Apache JMeter tested with 5.6.3
- NATS Server
- Telegraf
- Grafana
- InfluxDB ver2.0
- Custom JMeter Backend Listener (NATS publisher implementation)

## Backend Listener JAR Setup

### Plugin
- Package the compiled classes into a .jar
- Place the JAR in the JMeter installation folder: `apache-jmeter-5.6.3/lib/ext/`

### Configure Backend Listener in JMeter GUI
- Add Backend Listener to your test plan
- Select your custom NATS listener class
- Add parameters:
  - `nats.server = nats://localhost:4222` (NATS URL)

![JMeter backend listener configuration](media/image1.png)

## Visualization in Grafana
- Add Influx DB v2 as a data source
- Input the dashboard

[https://drive.google.com/drive/folders/1-PPv-WCOddwTG4Jyg0KAGs0sEPjNhyNN?usp=sharing](https://drive.google.com/drive/folders/1-PPv-WCOddwTG4Jyg0KAGs0sEPjNhyNN?usp=sharing)
