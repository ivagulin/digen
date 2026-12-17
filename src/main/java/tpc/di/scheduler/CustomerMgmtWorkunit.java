/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.scheduler;

import pdgf.core.dataGenerator.beans.WorkUnit;
import tpc.di.CustomerAccountBlackBox;
import tpc.di.scheduler.CustomerMgmtScheduler.TableFieldUpdateTripple;

/**
 * @author Michael Frank
 * @version 1.0 27.06.2012
 */

public class CustomerMgmtWorkunit extends WorkUnit {

	public CustomerAccountBlackBox.CaACTION action;
	public TableFieldUpdateTripple[] tableFieldUpdateTripple;
	public long rowsThisUpdate;

	public CustomerMgmtWorkunit(CustomerAccountBlackBox.CaACTION action,
			TableFieldUpdateTripple[] tableFieldUpdateTripple,
			long rowsThisUpdate, long id, int tableID, int updateID,
			long rowStart, long rowStop) {
		super(id, tableID, updateID, rowStart, rowStop);
		this.action = action;
		this.tableFieldUpdateTripple = tableFieldUpdateTripple;
		this.rowsThisUpdate = rowsThisUpdate;

	}

	public CustomerMgmtWorkunit() {
	}

	public CustomerMgmtWorkunit(int sortingID, CustomerMgmtWorkunit[] updates) {
		super(sortingID, updates);

	}
}