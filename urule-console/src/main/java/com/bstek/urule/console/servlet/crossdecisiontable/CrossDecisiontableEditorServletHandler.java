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
package com.bstek.urule.console.servlet.crossdecisiontable;

import java.io.IOException;
import java.io.PrintWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;

import com.bstek.urule.console.servlet.RenderPageServletHandler;

/**
 * 交叉决策表编辑器页面入口，结构与决策表编辑器一致：
 * URL 里带方法名时走父类的反射调用（如保存、读取自定义内容），
 * 否则渲染编辑器 HTML 页面。
 *
 * @author Jacky.gao
 * @since 2026年12月9日
 */
public class CrossDecisiontableEditorServletHandler extends RenderPageServletHandler {
	@Override
	public void execute(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
		String method = retriveMethod(req);
		if (method != null) {
			invokeMethod(method, req, resp);
		} else {
			VelocityContext context = new VelocityContext();
			context.put("contextPath", req.getContextPath());
			String file = req.getParameter("file");
			String project = buildProjectNameFromFile(file);
			if (project != null) {
				context.put("project", project);
			}
			resp.setContentType("text/html");
			resp.setCharacterEncoding("utf-8");
			Template template = ve.getTemplate("html/crossdecisiontable-editor.html", "utf-8");
			PrintWriter writer = resp.getWriter();
			template.merge(context, writer);
			writer.close();
		}
	}

	@Override
	public String url() {
		return "/crossdecisiontableeditor";
	}
}
