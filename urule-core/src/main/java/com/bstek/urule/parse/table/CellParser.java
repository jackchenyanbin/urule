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
package com.bstek.urule.parse.table;

import java.util.Collection;

import org.apache.commons.lang3.StringUtils;
import org.dom4j.Element;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;

import com.bstek.urule.model.table.Cell;
import com.bstek.urule.parse.ActionParser;
import com.bstek.urule.parse.Parser;
import com.bstek.urule.parse.ValueParser;

/**
 * @author Jacky.gao
 * @since 2015年1月19日
 */
public class CellParser implements Parser<Cell>,ApplicationContextAware {
	private JointParser jointParser;
	private ValueParser valueParser;
	private Collection<ActionParser> actionParsers;
	public Cell parse(Element element) {
		Cell cell=new Cell();
		cell.setRow(Integer.valueOf(element.attributeValue("row")));
		cell.setCol(Integer.valueOf(element.attributeValue("col")));
		//设计器保存的文件总是带 rowspan，但手工编写的规则文件容易漏掉，缺省按不合并处理，
		//避免 Integer.valueOf(null) 抛 NumberFormatException 让整个知识包构建失败
		String rowspan=element.attributeValue("rowspan");
		cell.setRowspan(StringUtils.isBlank(rowspan) ? 1 : Integer.valueOf(rowspan));
		for(Object obj:element.elements()){
			if(obj==null || !(obj instanceof Element)){
				continue;
			}
			Element ele=(Element)obj;
			String name=ele.getName();
			if(jointParser.support(name)){
				cell.setJoint(jointParser.parse(ele));
			}else if(valueParser.support(name)){
				cell.setValue(valueParser.parse(ele));
			}else{
				for(ActionParser parser:actionParsers){
					if(parser.support(name)){
						cell.setAction(parser.parse(ele));
						break;
					}
				}
			}
		}
		return cell;
	}
	public boolean support(String name) {
		return name.equals("cell");
	}
	public void setJointParser(JointParser jointParser) {
		this.jointParser = jointParser;
	}
	public void setValueParser(ValueParser valueParser) {
		this.valueParser = valueParser;
	}
	public void setApplicationContext(ApplicationContext applicationContext)
			throws BeansException {
		actionParsers=applicationContext.getBeansOfType(ActionParser.class).values();
	}
}
