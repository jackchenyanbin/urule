/**
 * 交叉决策表编辑器入口（webpack entry: crossDecisionTableEditor）。
 * 这里只做依赖装配：交叉决策表复用了决策表的条件/赋值单元格组件，
 * 但不使用 Handsontable，因此决策表入口里的表格相关依赖没有引入。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
import '../../../node_modules/bootstrap/dist/css/bootstrap.css';
import '../bootstrap-table.min.css';
import '../context.standalone.css';
import '../../css/iconfont.css';
import '../urule/ruleset.css';
import '../common/jquery.utils.js';
import '../bootstrap-table.min.js';
import '../Math.uuid.js';
import '../../Remark.js';
import '../common/URule.js';
import '../common/contextMenu.js';
import '../common/Context.js';
import '../urule/RuleFactory.js';
import '../common/ComparisonOperator.js';
import '../common/ComplexArithmetic.js';
import '../common/VariableValue.js';
import '../common/ResourceListDialog.js';
import '../common/ResourceVersionDialog.js';
import '../common/ConstantValue.js';
import '../urule/ConfigActionDialog.js';
import '../urule/ConfigConstantDialog.js';
import '../urule/ConfigParameterDialog.js';
import '../urule/ConfigVariableDialog.js';
import '../urule/ActionType.js';
import '../urule/PrintAction.js';
import '../urule/AssignmentAction.js';
import '../urule/SimpleArithmetic.js';
import '../urule/RuleProperty.js';
import '../decisiontable/Join.js';
import '../decisiontable/Connection.js';
import '../common/InputType.js';
import '../common/NextType.js';
import '../common/Paren.js';
import '../common/MethodParameter.js';
import '../common/MethodAction.js';
import '../common/ParameterValue.js';
import '../common/MethodValue.js';
import '../common/FunctionProperty.js';
import '../common/FunctionParameter.js';
import '../common/FunctionValue.js';
import '../common/SimpleValue.js';
import '../decisiontable/Condition.js';
import '../decisiontable/CellCondition.js';
import '../decisiontable/CellContent.js';
import '../urule/Rule.js';
import './CrossDecisionTable.js';

import KnowledgeTreeDialog from '../../components/dialog/component/KnowledgeTreeDialog.jsx';
import React from 'react';
import {createRoot} from 'react-dom/client';

$(document).ready(function () {
    createRoot(document.getElementById('dialogContainer')).render(
        <KnowledgeTreeDialog/>
    );
    new URule.CrossDecisionTable('container');
});
