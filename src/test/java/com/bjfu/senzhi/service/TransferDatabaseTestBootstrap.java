package com.bjfu.senzhi.service;

import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.core.env.*;
import java.io.*;
import java.net.URL;
import java.util.*;
import java.util.function.Supplier;

/** Test-only fail-closed bootstrap. No context or DataSource exists before validation. */
final class TransferDatabaseTestBootstrap {
    static final String URL = "jdbc:mysql://127.0.0.1:13366/senzhi_m5_transfer_prefill_20261203?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true";
    static final String UUID_KEY = "m5.transfer.expectedServerUuid";
    private TransferDatabaseTestBootstrap() { }

    static ClassPathXmlApplicationContext open() throws IOException {
        return open(TransferDatabaseTestBootstrap.class.getClassLoader(),new StandardEnvironment(),ClassPathXmlApplicationContext::new);
    }
    static ClassPathXmlApplicationContext open(ClassLoader loader,ConfigurableEnvironment environment,
            Supplier<ClassPathXmlApplicationContext> factory) throws IOException {
        Properties base=loadUnique(loader,"jdbc.properties");
        Properties local=loadUnique(loader,"jdbc.properties.local");
        return open(base,local,environment,factory);
    }
    private static Properties loadUnique(ClassLoader loader,String name) throws IOException {
        Enumeration<URL> found=loader.getResources(name);
        if(!found.hasMoreElements())throw new IllegalStateException("Required isolated test configuration is missing: "+name);
        URL resource=found.nextElement();
        if(found.hasMoreElements())throw new IllegalStateException("Ambiguous isolated test configuration: "+name);
        Properties properties=new Properties();
        try(InputStream in=resource.openStream()){properties.load(in);}
        return properties;
    }
    static ClassPathXmlApplicationContext open(Properties base,Properties local,
            ConfigurableEnvironment environment,Supplier<ClassPathXmlApplicationContext> factory) {
        if(local==null || !local.containsKey("jdbc.url"))throw new IllegalStateException("Explicit isolated JDBC configuration is required");
        Properties merged=new Properties();if(base!=null)merged.putAll(base);merged.putAll(local);
        Map<String,Object> verified=new HashMap<>();
        for(String key:Arrays.asList("jdbc.url","jdbc.driver","jdbc.username","jdbc.password")){
            // Same precedence as Spring: environment/system properties before local file properties.
            String value=environment.getProperty(key,merged.getProperty(key));
            if(value==null)throw new IllegalStateException("Missing isolated JDBC property: "+key);
            verified.put(key,environment.resolveRequiredPlaceholders(value));
        }
        com.bjfu.senzhi.support.TestDatabaseGuard.requireIsolatedUrl((String) verified.get("jdbc.url"));
        if(!URL.equals(verified.get("jdbc.url")))throw new IllegalStateException("Refusing non-isolated effective JDBC target");
        if(!"com.mysql.cj.jdbc.Driver".equals(verified.get("jdbc.driver")))throw new IllegalStateException("Refusing unexpected JDBC driver");
        String uuid=local.getProperty(UUID_KEY,"");
        if(!uuid.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"))throw new IllegalStateException("Explicit isolated server UUID is required");
        verified.put(UUID_KEY,uuid);
        // Pin the validated effective values so refresh cannot fall back to default file values.
        environment.getPropertySources().addFirst(new MapPropertySource("m5TransferVerifiedJdbc",verified));
        ClassPathXmlApplicationContext context=factory.get();
        try{
            context.setEnvironment(environment);
            context.setConfigLocation("spring/spring-context.xml");
            context.refresh();
            return context;
        }catch(RuntimeException|Error e){context.close();throw e;}
    }
}
