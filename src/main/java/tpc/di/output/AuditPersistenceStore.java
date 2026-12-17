/*******************************************************************************
 * Copyright (c) 2013, bankmark and/or its affiliates. All rights reserved. 
 * bankmark UG PROPRIETARY/CONFIDENTIAL. Use is subject to license terms.
 *
 *
 ******************************************************************************/
package tpc.di.output;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author Michael Frank (michael.frank@bankmark.de) 
 * @version 1.0 25.04.2012
 */
public class AuditPersistenceStore {
	private static final AuditPersistenceStore me = new AuditPersistenceStore();
	private ConcurrentHashMap<Object, Object> store = new ConcurrentHashMap<Object, Object>();

	private AuditPersistenceStore() {
	};

	public static AuditPersistenceStore instance() {
		return me;
	}

	public void clear() {
		store.clear();

	}

	public Map getStore() {
		return store;
	}
	
	public static Map store() {
		return me.store;
	}
	
	public static Object put(Object key, Object value) {
		return me.store.put(key, value);
	}
	
	public static Object get(Object key) {
		return me.store.get(key);
	}
	
}
