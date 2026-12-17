/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.output;

import pdgf.core.dbSchema.Project;
import tpc.di.output.TradeSourceOutput.TradeSourceRowDataDTO;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 21.04.2012
 */
public interface TradeSourceCounter {

	
	
	/**
	 * Called before first data arrives at NewLineAuditData();
	 * Initialize required resources like counters. 
	 * @param p
	 * @param numberOfBatches
	 */
	public void initialize(Project p, int numberOfBatches);
		

	/**
	 * Concurrent Access!
	 * Data to be analyzed and audited
	 * @param rdto 
	 * @param batchID
	 */
	public void NewLineAuditData(TradeSourceRowDataDTO rdto,int batchID);
	
	
	/**
	 * Called at end of generation to retrieve the accumulated audit data for the provided batch
	 *
	 * @param batchID audit data for this batchID is requested
	 * @param buffer append you formated audit records here.
	 * @param delimiter delimiter to use
	 * @return
	 */
	public void retrieveAuditData(int batchID, StringBuilder buffer, char delimiter);	
}
