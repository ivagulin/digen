/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.output;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.log4j.Logger;

import pdgf.Controller;
import pdgf.common.events.GenerationEvent;
import pdgf.common.events.GenerationEventListener;
import pdgf.common.jmx.SelfMonitoring;
import pdgf.common.util.xml.XmlException;
import pdgf.core.dbSchema.Project;
import tpc.di.TPC_DI_CONSTANTS;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 11.06.2012
 */
public class AuditTotalRecordsSummaryWriter implements GenerationEventListener {
	private static final Logger log = Logger
			.getLogger(AuditTotalRecordsSummaryWriter.class);

	public AuditTotalRecordsSummaryWriter() {
		Controller.getInstance().getDataGenerator()
				.registerGenerationEventListener(this);
	}

	@Override
	public void newGenerationEvent(GenerationEvent event) {

		switch (event.getEvent()) {
		case GENERATION_FINISHED:

			writeSummary();
			break;

		case GENERATION_STARTED:
			initialize();

			break;

		default:
			// ignore
			return;
		}

	}

	protected void initialize() {
		Project p = Controller.getInstance().getProject();
		int NUMBER_OF_BATCHES;
		try {
			NUMBER_OF_BATCHES = TPC_DI_CONSTANTS.PROPERTY.NUMBER_OF_BATCHES
					.get(p).intValue() + 1;// +1 to include historical Batch1/

			AuditPersistenceStore.instance().clear();
			Map store = AuditPersistenceStore.instance().getStore();

			List<Long>[] recordsPerBatch = new List[NUMBER_OF_BATCHES];
			for (int i = 0; i < recordsPerBatch.length; i++) {
				recordsPerBatch[i] = new ArrayList<Long>();
			}
			store.put(
					TPC_DI_CONSTANTS.AUDIT.TOTAL_RECORDS_PER_BATCH.toString(),
					recordsPerBatch);
		} catch (XmlException e) {
			e.printStackTrace();
		}

	}

	private void writeSummary() {
		Map store = AuditPersistenceStore.instance().getStore();
		Project p = Controller.getInstance().getProject();
		long sumAllBatches = 0;
		try {
			int NUMBER_OF_BATCHES = TPC_DI_CONSTANTS.PROPERTY.NUMBER_OF_BATCHES
					.get(p).intValue() + 1;// +1 to include historical Batch1/

			for (int currentBatch = 0; currentBatch < NUMBER_OF_BATCHES; currentBatch++) {
				long recordsPerBatch = writeBatchSummary(currentBatch, store, p);
				sumAllBatches += recordsPerBatch;
				log.warn(this.getClass().getSimpleName()
						+ " - TotalRecords for Batch" + (currentBatch + 1)
						+ ": " + recordsPerBatch);
				SelfMonitoring.instance().storeGenerationInfo(
						"RecordsBatch#" + (currentBatch + 1), recordsPerBatch);
			}

		} catch (XmlException e) {
			e.printStackTrace();
		}

		long runningTime = 1L + Controller.getInstance().getDataGenerator()
				.getRunningTime();

		double recordsPerSec = (double) sumAllBatches * 1000 / runningTime;
		log.warn(this.getClass().getSimpleName()
				+ " - TotalRecords all Batches: " + sumAllBatches + " "
				+ String.format("%.2f", recordsPerSec) + " records/second");
		SelfMonitoring.instance().storeGenerationInfo("RecordsBatch#ALL",
				sumAllBatches, (long) recordsPerSec, "records/second");
	}

	private long writeBatchSummary(int batchID, Map store, Project p) {

		// Deactivated. for future use
		long recordSum = 0;
		Object o = store.get(TPC_DI_CONSTANTS.AUDIT.TOTAL_RECORDS_PER_BATCH
				.toString());

		if (o instanceof List[]) {
			List<Long>[] records = (List<Long>[]) o;
			List<Long> recordsBatch = records[batchID];

			for (long record : recordsBatch) {
				// System.out.println("\n\t"+record);
				recordSum += record;
			}

		} else {
			log.warn("TotalRecords for Batch" + (batchID + 1) + " are missing");
		}

		return recordSum;
	}
}