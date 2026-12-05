package com.bjfu.senzhi.service;

import com.bjfu.senzhi.service.identify.BizAccessPolicy;
import com.bjfu.senzhi.service.identify.RelatedFileReadService;
import com.bjfu.senzhi.service.impl.QuestionAccessPolicy;
import org.junit.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 策略注册检查（不启动 Spring 容器、不连库）：
 * 1) QUESTION 策略带 @Service 且落在 component-scan 覆盖的包内；
 * 2) 工程内 BizAccessPolicy 实现集合固定，且只有 QuestionAccessPolicy 认领 QUESTION；
 * 3) 文件服务仍按 List<BizAccessPolicy> 注入，注册点未被改造。
 */
public class QuestionPolicyRegistrationTest {

    private static final String SCANNED_PACKAGE = "com.bjfu.senzhi.service";

    @Test
    public void questionPolicyIsSpringService() {
        assertNotNull(QuestionAccessPolicy.class.getAnnotation(Service.class));
        assertTrue(BizAccessPolicy.class.isAssignableFrom(QuestionAccessPolicy.class));
        assertTrue(new QuestionAccessPolicy().supports("QUESTION"));
        assertFalse(new QuestionAccessPolicy().supports("EXPERT_PROOF"));
    }

    @Test
    public void springContextScansServicePackage() throws Exception {
        String xml = readResource("spring/spring-context.xml");
        assertTrue("spring-context.xml 必须扫描 " + SCANNED_PACKAGE,
                xml.contains(SCANNED_PACKAGE));
        assertTrue("QUESTION 策略必须位于被扫描的包内",
                QuestionAccessPolicy.class.getPackage().getName().startsWith(SCANNED_PACKAGE));
    }

    @Test
    public void onlyOnePolicyClaimsQuestion() throws Exception {
        List<Class<?>> implementors = scannedPolicyClasses();
        Set<String> names = new HashSet<>();
        for (Class<?> c : implementors) names.add(c.getSimpleName());
        assertEquals("BizAccessPolicy 实现集合发生变化时必须复核注册与优先级",
                new HashSet<>(Arrays.asList("QuestionAccessPolicy", "ObservationAccessPolicy", "IdentifyTaskAccessPolicy")),
                names);

        int claims = 0;
        for (Class<?> c : implementors) {
            BizAccessPolicy p = instantiate(c);
            if (p != null && p.supports("QUESTION")) {
                claims++;
                assertEquals(QuestionAccessPolicy.class, c);
            }
        }
        assertEquals("同一 bizType 命中多个策略会触发 503 策略冲突", 1, claims);
    }

    @Test
    public void fileServiceInjectsPolicyLists() throws Exception {
        // 正式读取链路按 BizAccessPolicy 集合注入；另一集合是未接线的旧协议，这里同时锁定两者，避免误接。
        assertListField(RelatedFileReadService.class, "businessPolicies", BizAccessPolicy.class);
        assertListField(RelatedFileReadService.class, "policies",
                com.bjfu.senzhi.service.identify.RelatedFileAccessPolicy.class);
    }

    private void assertListField(Class<?> owner, String name, Class<?> element) throws Exception {
        Field f = owner.getDeclaredField(name);
        Type generic = f.getGenericType();
        assertTrue(generic instanceof ParameterizedType);
        ParameterizedType pt = (ParameterizedType) generic;
        assertEquals(List.class, pt.getRawType());
        assertEquals(element, pt.getActualTypeArguments()[0]);
    }

    private List<Class<?>> scannedPolicyClasses() throws Exception {
        ClassPathScanningCandidateComponentProvider provider =
                new ClassPathScanningCandidateComponentProvider(false);
        // @Service 是 @Component 的元注解；用 meta 匹配才能同时覆盖 @Component 标注的策略实现。
        provider.addIncludeFilter(new org.springframework.core.type.filter.AnnotationTypeFilter(
                org.springframework.stereotype.Component.class, true));
        List<Class<?>> result = new ArrayList<>();
        for (BeanDefinition def : provider.findCandidateComponents(SCANNED_PACKAGE)) {
            Class<?> c = Class.forName(def.getBeanClassName());
            if (BizAccessPolicy.class.isAssignableFrom(c)) result.add(c);
        }
        return result;
    }

    private BizAccessPolicy instantiate(Class<?> c) {
        try {
            return (BizAccessPolicy) c.newInstance();
        } catch (Exception noDefaultConstructor) {
            return null; // 依赖注入型策略在容器外无法实例化，集合断言已覆盖其存在性
        }
    }

    private String readResource(String path) throws Exception {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(path)) {
            assertNotNull(path + " 不在 classpath", in);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return new String(out.toByteArray(), "UTF-8");
        }
    }
}
