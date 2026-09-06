package tw.com.insurance.api.architecture;

import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.Optional;
import java.util.Set;

/** 鎖定所有後端 feature 的 application contract、共用模組及循環依賴邊界。 */
@AnalyzeClasses(packages = "tw.com.insurance.api", importOptions = ImportOption.DoNotIncludeTests.class)
class FeatureModuleBoundaryTest {
	private static final String BASE_PACKAGE = "tw.com.insurance.api.";
	private static final Set<String> FEATURES = Set.of("authorization", "codedefinition", "customer", "inquiry",
			"metadata", "newcontract", "postalcode", "review", "security");

	@ArchTest
	static final ArchRule 跨功能只能依賴對方ApplicationContract = classes().that().resideInAnyPackage(featurePackages())
			.should(onlyUseOtherFeatureApplicationContracts());

	@ArchTest
	static final ArchRule ApplicationContract只能依賴Java與自身Contract = classes().that()
			.resideInAnyPackage(applicationPackages()).should(onlyUseJavaAndOwnApplicationContract());

	@ArchTest
	static final ArchRule Common不得反向依賴業務功能 = noClasses().that().resideInAPackage("tw.com.insurance.api.common..")
			.should().dependOnClassesThat().resideInAnyPackage(featurePackages());

	@ArchTest
	static final ArchRule 後端頂層功能不得形成循環依賴 = slices().matching("tw.com.insurance.api.(*)..").should().beFreeOfCycles();

	/** 建立全部受治理 feature 的 ArchUnit package pattern。 */
	private static String[] featurePackages() {
		return FEATURES.stream().sorted().map(feature -> BASE_PACKAGE + feature + "..").toArray(String[]::new);
	}

	/** 建立全部 feature application contract 的 ArchUnit package pattern。 */
	private static String[] applicationPackages() {
		return FEATURES.stream().sorted().map(feature -> BASE_PACKAGE + feature + ".application..")
				.toArray(String[]::new);
	}

	/** 禁止來源 feature 引用另一個 feature 的 controller、domain、service、dto 或 persistence。 */
	private static ArchCondition<JavaClass> onlyUseOtherFeatureApplicationContracts() {
		return new ArchCondition<>("跨功能時只依賴目標 feature 的 application contract") {
			@Override
			public void check(JavaClass source, ConditionEvents events) {
				String sourceFeature = featureOf(source.getPackageName()).orElseThrow();
				for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
					JavaClass target = dependency.getTargetClass();
					Optional<String> targetFeature = featureOf(target.getPackageName());
					if (targetFeature.isEmpty() || sourceFeature.equals(targetFeature.get())) {
						continue;
					}
					String allowedPrefix = BASE_PACKAGE + targetFeature.get() + ".application";
					if (!target.getPackageName().startsWith(allowedPrefix)) {
						events.add(SimpleConditionEvent.violated(source,
								dependency.getDescription() + "；跨功能只允許依賴 " + allowedPrefix));
					}
				}
			}
		};
	}

	/** 禁止 application contract 依賴 framework、同 feature 內部或其他 feature。 */
	private static ArchCondition<JavaClass> onlyUseJavaAndOwnApplicationContract() {
		return new ArchCondition<>("只依賴 Java 標準類別與自身 application contract") {
			@Override
			public void check(JavaClass source, ConditionEvents events) {
				String ownApplication = BASE_PACKAGE + featureOf(source.getPackageName()).orElseThrow()
						+ ".application";
				for (Dependency dependency : source.getDirectDependenciesFromSelf()) {
					String targetPackage = dependency.getTargetClass().getPackageName();
					if (!targetPackage.startsWith("java.") && !targetPackage.startsWith(ownApplication)) {
						events.add(SimpleConditionEvent.violated(source,
								dependency.getDescription() + "；application contract 不得依賴 framework 或內部實作"));
					}
				}
			}
		};
	}

	/** 從專案 package 解析受治理的頂層 feature。 */
	private static Optional<String> featureOf(String packageName) {
		if (!packageName.startsWith(BASE_PACKAGE)) {
			return Optional.empty();
		}
		String remainder = packageName.substring(BASE_PACKAGE.length());
		String feature = remainder.split("\\.", 2)[0];
		return FEATURES.contains(feature) ? Optional.of(feature) : Optional.empty();
	}
}
