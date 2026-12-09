/*******************************************************************************
 * Copyright 2017 Bstek
 * 
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License.  You may obtain a copy
 * of the License at
 * 
 *   http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.  See the
 * License for the specific language governing permissions and limitations under
 * the License.
 ******************************************************************************/
package com.bstek.urule.model.table;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.bstek.urule.model.rule.Library;

/**
 * 交叉决策表。与普通决策表（{@link DecisionTable}）每一行是一套完整条件、每一列各自
 * 决定“条件/赋值/执行方法”不同，交叉决策表的行与列都是条件维度：
 * 第 0 列的各单元格保存行条件，第 0 行的各单元格保存列条件，
 * 其余单元格保存这两个条件同时成立时要执行的动作（通常是赋值）。
 * 因此一张 n 行 m 列的交叉表会展开出 (n-1)*(m-1) 条规则，
 * 适合“年龄区间 x 收入区间 -> 风险等级”这类二维矩阵式的业务规则。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
public class CrossDecisionTable {
	/** 行条件所在的列号，交叉表最左边一列。 */
	public static final int ROW_CRITERIA_COLUMN = 0;
	/** 列条件所在的行号，交叉表最上面一行。 */
	public static final int COL_CRITERIA_ROW = 0;

	private Integer salience;
	private Date effectiveDate;
	private Date expiresDate;
	private Boolean enabled;
	private Boolean debug;
	private String remark;
	private List<Row> rows;
	private List<Column> columns;
	private Map<String, Cell> cellMap;
	private List<Library> libraries;
	/** 行条件比较的左侧变量，来自 row-variable 元素。 */
	private TableVariable rowVariable;
	/** 列条件比较的左侧变量，来自 column-variable 元素。 */
	private TableVariable columnVariable;
	/** 交叉单元格赋值的目标变量，来自 assign-variable 元素。 */
	private TableVariable assignVariable;

	public Integer getSalience() {
		return salience;
	}
	public void setSalience(Integer salience) {
		this.salience = salience;
	}
	public Date getEffectiveDate() {
		return effectiveDate;
	}
	public void setEffectiveDate(Date effectiveDate) {
		this.effectiveDate = effectiveDate;
	}
	public Date getExpiresDate() {
		return expiresDate;
	}
	public void setExpiresDate(Date expiresDate) {
		this.expiresDate = expiresDate;
	}
	public Boolean getEnabled() {
		return enabled;
	}
	public void setEnabled(Boolean enabled) {
		this.enabled = enabled;
	}
	public Boolean getDebug() {
		return debug;
	}
	public void setDebug(Boolean debug) {
		this.debug = debug;
	}
	public String getRemark() {
		return remark;
	}
	public void setRemark(String remark) {
		this.remark = remark;
	}
	public List<Row> getRows() {
		return rows;
	}
	public List<Column> getColumns() {
		return columns;
	}
	public Map<String, Cell> getCellMap() {
		return cellMap;
	}
	public List<Library> getLibraries() {
		return libraries;
	}
	public void setLibraries(List<Library> libraries) {
		this.libraries = libraries;
	}
	public TableVariable getRowVariable() {
		return rowVariable;
	}
	public void setRowVariable(TableVariable rowVariable) {
		this.rowVariable = rowVariable;
	}
	public TableVariable getColumnVariable() {
		return columnVariable;
	}
	public void setColumnVariable(TableVariable columnVariable) {
		this.columnVariable = columnVariable;
	}
	public TableVariable getAssignVariable() {
		return assignVariable;
	}
	public void setAssignVariable(TableVariable assignVariable) {
		this.assignVariable = assignVariable;
	}
	public void addLibrary(Library library) {
		if (libraries == null) {
			libraries = new ArrayList<Library>();
		}
		libraries.add(library);
	}
	public void addRow(Row row) {
		if (rows == null) {
			rows = new ArrayList<Row>();
		}
		rows.add(row);
	}
	public void addColumn(Column col) {
		if (columns == null) {
			columns = new ArrayList<Column>();
		}
		columns.add(col);
	}
	public void addCell(Cell cell) {
		if (cellMap == null) {
			cellMap = new HashMap<String, Cell>();
		}
		cellMap.put(buildCellKey(cell.getRow(), cell.getCol()), cell);
	}
	/**
	 * 取指定位置的单元格，交叉表不像普通决策表那样做纵向合并继承，
	 * 所以这里是精确查找，找不到返回 null，由调用方决定跳过还是报错。
	 */
	public Cell getCell(int row, int col) {
		if (cellMap == null) {
			return null;
		}
		return cellMap.get(buildCellKey(row, col));
	}
	public String buildCellKey(int row, int col) {
		return row + "," + col;
	}
}
