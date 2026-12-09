package com.bstek.urule.console.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportResource;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.PropertySources;
import org.springframework.core.env.Environment;

import com.bstek.urule.builder.KnowledgeBuilder;
import com.bstek.urule.builder.ResourceLibraryBuilder;
import com.bstek.urule.console.DefaultKnowledgePackageService;
import com.bstek.urule.console.repository.RepositoryBuilder;
import com.bstek.urule.console.repository.RepositoryResourceProvider;
import com.bstek.urule.console.repository.RepositoryService;
import com.bstek.urule.console.repository.RepositoryServiceImpl;
import com.bstek.urule.console.repository.permission.PermissionService;
import com.bstek.urule.console.repository.permission.PermissionServiceImpl;
import com.bstek.urule.console.repository.permission.PermissionStore;
import com.bstek.urule.console.servlet.ResourceLoaderServletHandler;
import com.bstek.urule.console.servlet.action.ActionServletHandler;
import com.bstek.urule.console.servlet.common.CommonServletHandler;
import com.bstek.urule.console.servlet.console.ConsoleDebugWriter;
import com.bstek.urule.console.servlet.console.ConsoleServletHandler;
import com.bstek.urule.console.servlet.console.DebugMessageHolder;
import com.bstek.urule.console.servlet.constant.ConstantServletHandler;
import com.bstek.urule.console.servlet.crossdecisiontable.CrossDecisiontableEditorServletHandler;
import com.bstek.urule.console.servlet.decisiontable.DecisiontableEditorServletHandler;
import com.bstek.urule.console.servlet.decisiontree.DecisionTreeEditorServletHandler;
import com.bstek.urule.console.servlet.diagram.ReteDiagramServletHandler;
import com.bstek.urule.console.servlet.flow.RuleFlowDesignerServletHandler;
import com.bstek.urule.console.servlet.frame.FrameServletHandler;
import com.bstek.urule.console.servlet.knowledge.LoadKnowledgeServletHandler;
import com.bstek.urule.console.servlet.parameter.ParameterServletHandler;
import com.bstek.urule.console.servlet.permission.PermissionConfigServletHandler;
import com.bstek.urule.console.servlet.refactor.RefactorServletHandler;
import com.bstek.urule.console.servlet.respackage.HttpSessionKnowledgeCache;
import com.bstek.urule.console.servlet.respackage.PackageServletHandler;
import com.bstek.urule.console.servlet.ruleset.RuleSetServletEditorHandler;
import com.bstek.urule.console.servlet.scorecard.ScorecardEditorServletHandler;
import com.bstek.urule.console.servlet.scriptdecisiontable.ScriptDecisiontableEditorServletHandler;
import com.bstek.urule.console.servlet.ul.ULEditorServletHandler;
import com.bstek.urule.console.servlet.variable.VariableEditorServletHandler;
import com.bstek.urule.console.servlet.xml.XmlServletHandler;
import com.bstek.urule.dsl.DSLRuleSetBuilder;
import com.bstek.urule.parse.deserializer.FlowDeserializer;
import com.bstek.urule.runtime.BuiltInActionLibraryBuilder;
import com.bstek.urule.runtime.service.KnowledgePackageService;

/**
 * urule-console 的装配定义，取代早期的 {@code urule-console-context.xml}。
 *
 * <p>所有 bean 名称与原 XML 中的 id 逐字一致（注意 {@code urule.decisiontableEditorServletHandler}
 * 这类原有大小写），因为 {@code URuleServlet} 与各 ServletHandler 之间、以及使用方自定义的
 * ApplicationContext 都依赖这些名称。改动任何 id 都会导致控制台功能静默失效。
 *
 * <p>本类用 {@code proxyBeanMethods = false}（lite 模式），因此 bean 之间的引用一律通过方法参数注入，
 * 不能在方法体内直接调用其他 {@code @Bean} 方法——那样每次都会新建实例，破坏单例语义。
 *
 * <p>配置项读取走 {@link Environment}，不再使用 Spring 3 时代的 PropertyPlaceholderConfigurer：
 * 两个 {@code *-context.properties} 通过 {@link PropertySource} 以最低优先级进入 Environment，
 * 因此在 Spring Boot 下可直接由 application.properties（或命令行、环境变量）覆盖；
 * Java 配置里取不到时用方法内的默认值，避免早期那种「占位符未解析就把 {@code ${...}} 字面量塞进路径」的情况。
 *
 * <p>这里必须连 core 的默认值文件一起声明：Spring Boot 会自动注册一个严格解析的
 * {@code PropertySourcesPlaceholderConfigurer}，而 XML 里 {@code <context:property-placeholder>} 的
 * {@code location} 只参加到该 configurer 自己的属性集、不进 Environment；若不把文件放进 Environment，
 * Boot 的那个 configurer 会先执行并对 urule-core-context.xml 里的 {@code ${urule.*}} 抛出
 * “Could not resolve placeholder”导致启动失败。
 *
 * <p>原 XML 里的 {@code urule.console.propertyPlaceholderConfigurer} 已移除。
 *
 * @author Jacky.gao
 */
@Configuration(proxyBeanMethods = false)
@ImportResource("classpath:urule-core-context.xml")
@PropertySources({
		@PropertySource(value = "classpath:urule-core-context.properties", encoding = "UTF-8"),
		@PropertySource(value = "classpath:urule-console-context.properties", encoding = "UTF-8") })
public class URuleConsoleConfiguration {

	// ------------------------------------------------------------------
	// 仓库（JCR）相关
	// ------------------------------------------------------------------

	/**
	 * {@code urule.repository.dir} 无默认值时留空，由 {@link RepositoryBuilder#afterPropertiesSet()}
	 * 抛出「You need config "urule.repository.dir" property」的明确异常，而不是静默落到意外目录。
	 */
	@Bean(name = "urule.repositoryBuilder", destroyMethod = "destroy")
	public RepositoryBuilder repositoryBuilder(Environment environment) {
		RepositoryBuilder builder = new RepositoryBuilder();
		builder.setRepositoryXml(environment.getProperty("urule.repository.xml", ""));
		builder.setRepoHomeDir(environment.getProperty("urule.repository.dir", ""));
		builder.setRepositoryDatasourceName(environment.getProperty("urule.repository.datasourcename", ""));
		builder.setDatabaseType(environment.getProperty("urule.repository.databasetype", ""));
		return builder;
	}

	@Bean(name = "urule.repositoryService")
	public RepositoryServiceImpl repositoryService(
			@Qualifier("urule.repositoryBuilder") RepositoryBuilder repositoryBuilder,
			@Qualifier("urule.permissionService") PermissionService permissionService) {
		RepositoryServiceImpl service = new RepositoryServiceImpl();
		service.setRepositoryBuilder(repositoryBuilder);
		service.setPermissionService(permissionService);
		return service;
	}

	/**
	 * PermissionServiceImpl 与 RepositoryServiceImpl 相互依赖。XML 的 setter 注入可以容忍这种环，
	 * 但 {@code @Bean} 方法参数注入会在创建期直接触发 BeanCurrentlyInCreationException
	 * （即使开启 spring.main.allow-circular-references 也无效，该开关只作用于属性填充阶段），
	 * 因此这里对 RepositoryService 使用 {@code @Lazy} 注入代理，把解析推迟到首次调用。
	 */
	@Bean(name = "urule.permissionService")
	public PermissionServiceImpl permissionService(
			@Lazy @Qualifier("urule.repositoryService") RepositoryService repositoryService) {
		PermissionServiceImpl service = new PermissionServiceImpl();
		service.setRepositoryService(repositoryService);
		return service;
	}

	@Bean(name = "urule.repositoryResourceProvider")
	public RepositoryResourceProvider repositoryResourceProvider(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService) {
		RepositoryResourceProvider provider = new RepositoryResourceProvider();
		provider.setRepositoryService(repositoryService);
		return provider;
	}

	// ------------------------------------------------------------------
	// 知识库服务与缓存
	// ------------------------------------------------------------------

	@Bean(name = "urule.knowledgePackageService")
	public DefaultKnowledgePackageService knowledgePackageService(
			@Qualifier("urule.knowledgeBuilder") KnowledgeBuilder knowledgeBuilder,
			@Qualifier("urule.repositoryService") RepositoryService repositoryService) {
		DefaultKnowledgePackageService service = new DefaultKnowledgePackageService();
		service.setKnowledgeBuilder(knowledgeBuilder);
		service.setRepositoryService(repositoryService);
		return service;
	}

	@Bean(name = "urule.httpSessionKnowledgeCache")
	public HttpSessionKnowledgeCache httpSessionKnowledgeCache() {
		return new HttpSessionKnowledgeCache();
	}

	// ------------------------------------------------------------------
	// 控制台页面与调试输出
	// ------------------------------------------------------------------

	@Bean(name = "urule.debugMessageHolder")
	public DebugMessageHolder debugMessageHolder() {
		return new DebugMessageHolder();
	}

	@Bean(name = "urule.consoleServletHandler")
	public ConsoleServletHandler consoleServletHandler(
			@Qualifier("urule.debugMessageHolder") DebugMessageHolder debugMessageHolder) {
		ConsoleServletHandler handler = new ConsoleServletHandler();
		handler.setDebugMessageHolder(debugMessageHolder);
		return handler;
	}

	@Bean(name = "urule.consoleDebugWriter")
	public ConsoleDebugWriter consoleDebugWriter(
			@Qualifier("urule.debugMessageHolder") DebugMessageHolder debugMessageHolder) {
		ConsoleDebugWriter writer = new ConsoleDebugWriter();
		writer.setDebugMessageHolder(debugMessageHolder);
		return writer;
	}

	@Bean(name = "urule.frameServletHandler")
	public FrameServletHandler frameServletHandler(
			Environment environment,
			@Qualifier("urule.repositoryService") RepositoryService repositoryService) {
		FrameServletHandler handler = new FrameServletHandler();
		handler.setRepositoryService(repositoryService);
		handler.setWelcomePage(environment.getProperty("urule.welcomePage", ""));
		handler.setTitle(environment.getProperty("urule.console.title", "URule Console"));
		return handler;
	}

	@Bean(name = "urule.resourceLoaderServletHandler")
	public ResourceLoaderServletHandler resourceLoaderServletHandler() {
		return new ResourceLoaderServletHandler();
	}

	// ------------------------------------------------------------------
	// 各编辑器 ServletHandler
	// ------------------------------------------------------------------

	@Bean(name = "urule.loadKnowledgeServletHandler")
	public LoadKnowledgeServletHandler loadKnowledgeServletHandler(
			@Qualifier("urule.knowledgePackageService") KnowledgePackageService knowledgePackageService,
			Environment environment) {
		LoadKnowledgeServletHandler handler = new LoadKnowledgeServletHandler();
		handler.setKnowledgePackageService(knowledgePackageService);
		//知识包响应 gzip 开关，application.properties 可覆盖 jar 内默认值
		handler.setCompressKnowledgePackage(environment.getProperty("urule.knowledge.compress", Boolean.class, Boolean.TRUE));
		return handler;
	}

	@Bean(name = "urule.packageServletHandler")
	public PackageServletHandler packageServletHandler(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService,
			@Qualifier("urule.knowledgeBuilder") KnowledgeBuilder knowledgeBuilder,
			@Qualifier("urule.httpSessionKnowledgeCache") HttpSessionKnowledgeCache httpSessionKnowledgeCache) {
		PackageServletHandler handler = new PackageServletHandler();
		handler.setRepositoryService(repositoryService);
		handler.setKnowledgeBuilder(knowledgeBuilder);
		handler.setHttpSessionKnowledgeCache(httpSessionKnowledgeCache);
		return handler;
	}

	@Bean(name = "urule.reteDiagramServletHandler")
	public ReteDiagramServletHandler reteDiagramServletHandler(
			@Qualifier("urule.knowledgeBuilder") KnowledgeBuilder knowledgeBuilder,
			@Qualifier("urule.httpSessionKnowledgeCache") HttpSessionKnowledgeCache httpSessionKnowledgeCache) {
		ReteDiagramServletHandler handler = new ReteDiagramServletHandler();
		handler.setKnowledgeBuilder(knowledgeBuilder);
		handler.setHttpSessionKnowledgeCache(httpSessionKnowledgeCache);
		return handler;
	}

	@Bean(name = "urule.xmlServletHandler")
	public XmlServletHandler xmlServletHandler(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService,
			@Qualifier("urule.builtInActionLibraryBuilder") BuiltInActionLibraryBuilder builtInActionLibraryBuilder) {
		XmlServletHandler handler = new XmlServletHandler();
		handler.setRepositoryService(repositoryService);
		handler.setBuiltInActionLibraryBuilder(builtInActionLibraryBuilder);
		return handler;
	}

	@Bean(name = "urule.permissionConfigServletHandler")
	public PermissionConfigServletHandler permissionConfigServletHandler(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService,
			@Qualifier("urule.permissionService") PermissionStore permissionStore) {
		PermissionConfigServletHandler handler = new PermissionConfigServletHandler();
		handler.setRepositoryService(repositoryService);
		handler.setPermissionStore(permissionStore);
		return handler;
	}

	@Bean(name = "urule.ruleFlowDesignerServletHandler")
	public RuleFlowDesignerServletHandler ruleFlowDesignerServletHandler(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService,
			@Qualifier("urule.flowDeserializer") FlowDeserializer flowDeserializer) {
		RuleFlowDesignerServletHandler handler = new RuleFlowDesignerServletHandler();
		handler.setRepositoryService(repositoryService);
		handler.setFlowDeserializer(flowDeserializer);
		return handler;
	}

	@Bean(name = "urule.ulEditorServletHandler")
	public ULEditorServletHandler ulEditorServletHandler(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService,
			@Qualifier("urule.dslRuleSetBuilder") DSLRuleSetBuilder dslRuleSetBuilder,
			@Qualifier("urule.resourceLibraryBuilder") ResourceLibraryBuilder resourceLibraryBuilder) {
		ULEditorServletHandler handler = new ULEditorServletHandler();
		handler.setRepositoryService(repositoryService);
		handler.setDslRuleSetBuilder(dslRuleSetBuilder);
		handler.setResourceLibraryBuilder(resourceLibraryBuilder);
		return handler;
	}

	@Bean(name = "urule.commonServletHandler")
	public CommonServletHandler commonServletHandler(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService,
			@Qualifier("urule.builtInActionLibraryBuilder") BuiltInActionLibraryBuilder builtInActionLibraryBuilder) {
		CommonServletHandler handler = new CommonServletHandler();
		handler.setRepositoryService(repositoryService);
		handler.setBuiltInActionLibraryBuilder(builtInActionLibraryBuilder);
		return handler;
	}

	/**
	 * 重构入口（文件/项目名、变量常量参数名的引用同步更新）。
	 * URuleServlet 按类型发现 ServletHandler，因此新增 handler 只需在此注册。
	 */
	@Bean(name = "urule.refactorServletHandler")
	public RefactorServletHandler refactorServletHandler(
			@Qualifier("urule.repositoryService") RepositoryService repositoryService) {
		RefactorServletHandler handler = new RefactorServletHandler();
		handler.setRepositoryService(repositoryService);
		return handler;
	}

	@Bean(name = "urule.ruleSetServletEditorHandler")
	public RuleSetServletEditorHandler ruleSetServletEditorHandler() {
		return new RuleSetServletEditorHandler();
	}

	@Bean(name = "urule.decisionTreeEditorServletHandler")
	public DecisionTreeEditorServletHandler decisionTreeEditorServletHandler() {
		return new DecisionTreeEditorServletHandler();
	}

	@Bean(name = "urule.variableEditorServletHandler")
	public VariableEditorServletHandler variableEditorServletHandler() {
		return new VariableEditorServletHandler();
	}

	@Bean(name = "urule.constantServletHandler")
	public ConstantServletHandler constantServletHandler() {
		return new ConstantServletHandler();
	}

	@Bean(name = "urule.parameterServletHandler")
	public ParameterServletHandler parameterServletHandler() {
		return new ParameterServletHandler();
	}

	@Bean(name = "urule.actionServletHandler")
	public ActionServletHandler actionServletHandler() {
		return new ActionServletHandler();
	}

	@Bean(name = "urule.scorecardEditorServletHandler")
	public ScorecardEditorServletHandler scorecardEditorServletHandler() {
		return new ScorecardEditorServletHandler();
	}

	/** 注意 id 中 {@code decisiontable} 为小写 t，与原 XML 保持一致。 */
	@Bean(name = "urule.decisiontableEditorServletHandler")
	public DecisiontableEditorServletHandler decisiontableEditorServletHandler() {
		return new DecisiontableEditorServletHandler();
	}

	/** 注意 id 中 {@code Decisiontable} 的大小写，与原 XML 保持一致。 */
	@Bean(name = "urule.scriptDecisiontableEditorServletHandler")
	public ScriptDecisiontableEditorServletHandler scriptDecisiontableEditorServletHandler() {
		return new ScriptDecisiontableEditorServletHandler();
	}

	/**
	 * 交叉决策表编辑器。URuleServlet 按类型发现 ServletHandler，注册成 bean 即可通过
	 * /urule/crossdecisiontableeditor 访问。
	 */
	@Bean(name = "urule.crossDecisiontableEditorServletHandler")
	public CrossDecisiontableEditorServletHandler crossDecisiontableEditorServletHandler() {
		return new CrossDecisiontableEditorServletHandler();
	}
}
