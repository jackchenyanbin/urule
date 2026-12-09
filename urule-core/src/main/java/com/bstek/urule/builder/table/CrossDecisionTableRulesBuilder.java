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
package com.bstek.urule.builder.table;

import java.util.ArrayList;
import java.util.List;

import com.bstek.urule.RuleException;
import com.bstek.urule.action.AbstractAction;
import com.bstek.urule.action.Action;
import com.bstek.urule.action.VariableAssignAction;
import com.bstek.urule.model.rule.Rhs;
import com.bstek.urule.model.rule.Rule;
import com.bstek.urule.model.rule.Value;
import com.bstek.urule.model.rule.lhs.And;
import com.bstek.urule.model.rule.lhs.Criterion;
import com.bstek.urule.model.rule.lhs.Lhs;
import com.bstek.urule.model.table.Cell;
import com.bstek.urule.model.table.Column;
import com.bstek.urule.model.table.CrossDecisionTable;
import com.bstek.urule.model.table.Row;
import com.bstek.urule.model.table.TableVariable;

/**
 * 把交叉决策表展开成规则列表。每个非空的交叉单元格生成一条规则，
 * 条件部分是所在行的行条件与所在列的列条件的And 组合，动作部分是单元格内容。
 * 行、列条件缺失或单元格为空时不生成规则，这样用户只需填写矩阵中有业务含义的格子，
 * 不必为其余格子补占位条件。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
public class CrossDecisionTableRulesBuilder {
	private CellContentBuilder cellContentBuilder;

	public List<Rule> buildRules(CrossDecisionTable table) {
		List<Rule> rules = new ArrayList<Rule>();
		if (table.getRows() == null || table.getColumns() == null || table.getCellMap() == null) {
			return rules;
		}
		TableVariable rowVariable = table.getRowVariable();
		TableVariable columnVariable = table.getColumnVariable();
		if (rowVariable == null || columnVariable == null) {
			throw new RuleException("Cross-decision-table must declare both row-variable and column-variable.");
		}
		// CellContentBuilder 是按决策表的列取变量信息的，这里把行、列两个条件维度包装成列
		Column rowCriteriaColumn = toColumn(rowVariable);
		Column colCriteriaColumn = toColumn(columnVariable);
		for (Row row : table.getRows()) {
			if (row.getNum() == CrossDecisionTable.COL_CRITERIA_ROW) {
				continue;
			}
			Criterion rowCriterion = buildCriterion(table, row.getNum(), CrossDecisionTable.ROW_CRITERIA_COLUMN, rowCriteriaColumn);
			if (rowCriterion == null) {
				continue;
			}
			for (Column col : table.getColumns()) {
				if (col.getNum() == CrossDecisionTable.ROW_CRITERIA_COLUMN) {
					continue;
				}
				Cell content = table.getCell(row.getNum(), col.getNum());
				if (content == null || (content.getValue() == null && content.getAction() == null)) {
					continue;
				}
				Criterion colCriterion = buildCriterion(table, CrossDecisionTable.COL_CRITERIA_ROW, col.getNum(), colCriteriaColumn);
				if (colCriterion == null) {
					continue;
				}
				rules.add(buildRule(table, row, col, rowCriterion, colCriterion, content));
			}
		}
		return rules;
	}

	private Rule buildRule(CrossDecisionTable table, Row row, Column col, Criterion rowCriterion, Criterion colCriterion, Cell content) {
		Rule rule = new Rule();
		rule.setName("r" + row.getNum() + "c" + col.getNum());
		rule.setDebug(table.getDebug());
		rule.setSalience(table.getSalience());
		rule.setExpiresDate(table.getExpiresDate());
		rule.setEffectiveDate(table.getEffectiveDate());
		rule.setEnabled(table.getEnabled());
		Lhs lhs = new Lhs();
		And and = new And();
		and.addCriterion(rowCriterion);
		and.addCriterion(colCriterion);
		lhs.setCriterion(and);
		rule.setLhs(lhs);
		Rhs rhs = new Rhs();
		rule.setRhs(rhs);
		Value value = content.getValue();
		if (value != null) {
			TableVariable assign = table.getAssignVariable();
			if (assign == null) {
				throw new RuleException("Cross-decision-table cell[" + row.getNum() + "," + col.getNum() + "] has an assignment but the table declares no assign-variable.");
			}
			VariableAssignAction action = new VariableAssignAction();
			action.setValue(value);
			action.setDatatype(assign.getDatatype());
			action.setVariableName(assign.getVariableName());
			action.setVariableLabel(assign.getVariableLabel());
			action.setVariableCategory(assign.getVariableCategory());
			// 与普通决策表一致，靠列号递减的优先级保证同一行从左到右赋值
			action.setPriority(1000 - col.getNum());
			rhs.addAction(action);
		} else {
			Action action = content.getAction();
			((AbstractAction) action).setPriority(1000 - col.getNum());
			rhs.addAction(action);
		}
		return rule;
	}

	/**
	 * 表头单元格可以整体不填（例如只用了部分行），此时 CellContentBuilder 会拿到 null 并报空指针，
	 * 所以先判空，把“没有条件”统一表达为返回 null。
	 */
	private Criterion buildCriterion(CrossDecisionTable table, int row, int col, Column dimension) {
		Cell cell = table.getCell(row, col);
		if (cell == null) {
			return null;
		}
		return cellContentBuilder.buildCriterion(cell, dimension);
	}

	private Column toColumn(TableVariable variable) {
		Column col = new Column();
		col.setVariableCategory(variable.getVariableCategory());
		col.setVariableName(variable.getVariableName());
		col.setVariableLabel(variable.getVariableLabel());
		col.setDatatype(variable.getDatatype());
		return col;
	}

	public void setCellContentBuilder(CellContentBuilder cellContentBuilder) {
		this.cellContentBuilder = cellContentBuilder;
	}
}
