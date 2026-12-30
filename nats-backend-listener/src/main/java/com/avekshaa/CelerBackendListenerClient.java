package com.avekshaa;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.apache.jmeter.samplers.SampleResult;
import org.apache.jmeter.threads.JMeterContextService;
import org.apache.jmeter.visualizers.backend.AbstractBackendListenerClient;
import org.apache.jmeter.visualizers.backend.BackendListenerContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.nats.client.Connection;
import io.nats.client.Nats;

public class CelerBackendListenerClient extends AbstractBackendListenerClient {

	final class MetricTuple {
		String measurement;
		String tag;
		String field;
		long timestamp;

		MetricTuple(String measurement, String tag, String field, long timestamp) {
			this.measurement = measurement;
			this.tag = tag;
			this.field = field;
			this.timestamp = timestamp;
		}
	}

	private long startTime;
	private long endTime;
	private final Object lock = new Object();
	private static final Logger log = LoggerFactory.getLogger(CelerBackendListenerClient.class);
	private static final String TAG_OK = "ok";
	private static final String TAG_KO = "ko";
	private static final String DEFAULT_MEASUREMENT = "jmeter";
	private String measurement;
	private List<MetricTuple> metrics = new ArrayList<>();
	private Connection connection;

	@Override
	public void setupTest(BackendListenerContext context) throws Exception {
		startTime=LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();
		log.warn("Start time " + startTime);
		super.setupTest(context);
	    measurement = context.getParameter(
        "influxdb.measurement", DEFAULT_MEASUREMENT
        );
		String natsUrl = context.getParameter("nats.url", "nats://localhost:4222");
		connection = Nats.connect(natsUrl);
		
	}

	@Override
	public void handleSampleResults(List<SampleResult> sampleResults, BackendListenerContext context) {

		for (SampleResult result : sampleResults) {
			try {
				addMetricFromSampleResult(result);

			} catch (Exception e) {
				e.printStackTrace();
			}
		}
		log.warn("<<before publish>>");
		publishMetrics();
	}/* 

	private void addMetricFromSampleResult(SampleResult sampleResult) {
		String tags = "," + createTags(sampleResult);
		String fields = createFields(sampleResult);
		long timestamp = sampleResult.getTimeStamp();
		addMetric(DEFAULT_MEASUREMENT, tags, fields, timestamp);
	} */
	
	private void addMetricFromSampleResult(SampleResult sampleResult) {
    String tags = createTags(sampleResult);  // No leading comma
    String fields = createFields(sampleResult);
    long timestamp = sampleResult.getTimeStamp();
    addMetric(measurement, tags, fields, timestamp);
}

	public void addMetric(String measurement, String tag, String field, long timestamp) {
		synchronized (lock) {
			metrics.add(new MetricTuple(measurement, tag, field, timestamp));
		}
	}
	private void publishMetrics() {
		List<MetricTuple> copyMetrics;
		synchronized (lock) {
			if (metrics.isEmpty()) {
				return;
			}
			copyMetrics = metrics;
			metrics = new ArrayList<>(copyMetrics.size());
		}
		String message= generateData(copyMetrics);
		log.warn("message=>>",message);
		connection.publish("jmeter.results", message.getBytes());
	}

	private String generateData(List<MetricTuple> copyMetrics) {

		StringBuilder sb = new StringBuilder(copyMetrics.size() * 35);
		for (MetricTuple metric : copyMetrics) {
	    	//sb.append(metric.measurement).append(metric.tag).append(" ").append(metric.field).append(" ").append(metric.timestamp).append("000000").append("\n"); //$NON-NLS-3$
			sb.append(metric.measurement).append(",").append(metric.tag).append(" ").append(metric.field).append(" ").append(metric.timestamp * 1_000_000).append("\n");
     	}
		return sb.toString();
	}

	static String createTags(SampleResult sampleResult) {
		boolean isError = sampleResult.getErrorCount() != 0;
		String status = isError ? TAG_KO : TAG_OK;
		String label = StringUtils.strip(sampleResult.getSampleLabel(), "\" ");
		String transaction = tagToStringValue(label);
		return "status=" + status + ",transaction=" + transaction;
	}


	static final String tagToStringValue(String s) {
		return s.trim().replace(" ", "\\ ").replace(",", "\\,").replace("=", "\\=").replace("\n", "\\n");
	}

	/**
	 * For field always use a backslash character \ to escape " character
	 */
	static final String fieldToStringValue(String s) {
		return s.trim().replace("\"", "\\\"");
	}

	static String createFields(SampleResult sampleResult) {
		long duration = sampleResult.getTime();
		long latency = sampleResult.getLatency();
		long connectTime = sampleResult.getConnectTime();
		long bytes = sampleResult.getBytesAsLong();
		long sentBytes = sampleResult.getSentBytes();
		int activeThreads = JMeterContextService.getNumberOfThreads();
		int maxThreads = JMeterContextService.getTotalThreads();

		return "duration=" + duration + "i,ttfb=" + latency + "i,connectTime=" + connectTime + "i"
			+ ",bytes=" + bytes + "i,sentBytes=" + sentBytes + "i"
			+ ",at=" + activeThreads + "i,tt=" + maxThreads + "i";
	}


	@Override
	public void teardownTest(BackendListenerContext context) throws Exception {
		if (connection != null) {
			connection.close();
		}
		endTime=LocalDateTime.now().toInstant(ZoneOffset.UTC).toEpochMilli();;
		log.warn("execution time  " +(endTime-startTime));
		
		super.teardownTest(context);
	}

}
