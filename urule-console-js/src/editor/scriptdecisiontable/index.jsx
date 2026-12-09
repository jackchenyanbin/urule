/**
 * Created by Jacky.gao on 2016/8/4.
 */
import '../../../node_modules/codemirror/lib/codemirror.css';
import '../../../node_modules/codemirror/addon/hint/show-hint.css';
import '../../../node_modules/codemirror/addon/lint/lint.css';
import '../../../node_modules/bootstrap/dist/css/bootstrap.css';
import './cell.css';
import '../jquery.handsontable.full.min.css';
import '../bootstrap-table.min.css';
import '../context.standalone.css';
import '../../css/iconfont.css';
import '../urule/ruleset.css';

import '../common/URule.js';
import '../common/contextMenu.js';
import '../common/Context.js';

import '../urule/ConfigActionDialog.js';
import '../urule/ConfigConstantDialog.js';
import '../urule/ConfigParameterDialog.js';
import '../urule/ConfigVariableDialog.js';
import '../common/jquery.utils.js';
import '../jquery.handsontable.full.js';
import '../bootstrap-table.min.js';
import './ScriptDecisionTable.js';

import KnowledgeTreeDialog from '../../components/dialog/component/KnowledgeTreeDialog.jsx';
import React from 'react';
import {createRoot} from 'react-dom/client';

$(document).ready(function () {
    createRoot(document.getElementById('dialogContainer')).render(
        <KnowledgeTreeDialog/>
    );
    new URule.DecisionTable('container');
});