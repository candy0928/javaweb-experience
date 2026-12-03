package com.bjfu.senzhi.service;

import org.junit.*;
import org.springframework.context.support.ClassPathXmlApplicationContext;
import org.springframework.core.env.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import static org.junit.Assert.*;

/** Negative bootstrap tests never create a Spring context or contact a database. */
public class TransferDatabaseTestBootstrapTest {
    private final AtomicInteger contexts=new AtomicInteger(),connections=new AtomicInteger();
    private Driver trap;
    private Properties base,local;
    private StandardEnvironment environment;
    @Before public void setup() throws SQLException {
        base=new Properties();base.setProperty("jdbc.url","jdbc:mysql://localhost:3306/senzhi");
        base.setProperty("jdbc.driver","com.mysql.cj.jdbc.Driver");base.setProperty("jdbc.username","test");base.setProperty("jdbc.password","");
        local=new Properties();local.setProperty("jdbc.url",TransferDatabaseTestBootstrap.URL);
        local.setProperty(TransferDatabaseTestBootstrap.UUID_KEY,"11111111-2222-3333-4444-555555555555");
        environment=new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        trap=new Driver(){
            public boolean acceptsURL(String url){return true;}
            public Connection connect(String url,Properties info)throws SQLException{connections.incrementAndGet();throw new SQLException("Unexpected connection attempt");}
            public DriverPropertyInfo[] getPropertyInfo(String url,Properties info){return new DriverPropertyInfo[0];}
            public int getMajorVersion(){return 1;}public int getMinorVersion(){return 0;}public boolean jdbcCompliant(){return false;}
            public Logger getParentLogger(){return Logger.getGlobal();}
        };DriverManager.registerDriver(trap);
    }
    @After public void cleanup()throws SQLException{DriverManager.deregisterDriver(trap);}
    private void rejected(){
        try{TransferDatabaseTestBootstrap.open(base,local,environment,()->{
            contexts.incrementAndGet();
            try{DriverManager.getConnection("jdbc:unexpected:test");}catch(SQLException e){throw new AssertionError(e);}
            return new ClassPathXmlApplicationContext();
        });fail("Unsafe configuration was accepted");}
        catch(IllegalStateException expected){assertEquals(0,contexts.get());assertEquals(0,connections.get());}
    }
    @Test public void missingLocalFileCannotFallBackToDefault(){local=null;rejected();}
    @Test public void localFileWithoutUrlCannotFallBackToDefault(){local.remove("jdbc.url");rejected();}
    @Test public void wrongHostIsRejectedBeforeContext(){local.setProperty("jdbc.url",TransferDatabaseTestBootstrap.URL.replace("127.0.0.1","localhost"));rejected();}
    @Test public void wrongPortIsRejectedBeforeContext(){local.setProperty("jdbc.url",TransferDatabaseTestBootstrap.URL.replace("13366","3306"));rejected();}
    @Test public void wrongDatabaseIsRejectedBeforeContext(){local.setProperty("jdbc.url",TransferDatabaseTestBootstrap.URL.replace("senzhi_m5_transfer_prefill_20261203","senzhi"));rejected();}
    @Test public void environmentOverrideOfSafeLocalUrlIsRejected(){environment.getPropertySources().addFirst(new MapPropertySource("override",Collections.<String,Object>singletonMap("jdbc.url","jdbc:mysql://127.0.0.1:3306/senzhi")));rejected();}
    @Test public void placeholderOverrideIsResolvedBeforeValidation(){local.setProperty("jdbc.url","${test.jdbcTarget}");environment.getPropertySources().addFirst(new MapPropertySource("override",Collections.<String,Object>singletonMap("test.jdbcTarget","jdbc:mysql://127.0.0.1:3306/senzhi")));rejected();}
    @Test public void unapprovedConnectionOptionsAreRejected(){local.setProperty("jdbc.url",TransferDatabaseTestBootstrap.URL+"&socketFactory=unapproved.Factory");rejected();}
    @Test public void wrongDriverIsRejected(){local.setProperty("jdbc.driver","unexpected.Driver");rejected();}
    @Test public void missingExpectedUuidIsRejected(){local.remove(TransferDatabaseTestBootstrap.UUID_KEY);rejected();}
    @Test public void actualMissingResourceRefusesBeforeContext() throws java.io.IOException {
        ClassLoader withoutLocal=new ClassLoader(getClass().getClassLoader()){
            @Override public Enumeration<java.net.URL> getResources(String name)throws java.io.IOException{
                return "jdbc.properties.local".equals(name)?Collections.enumeration(Collections.<java.net.URL>emptyList()):super.getResources(name);
            }
        };
        try{
            TransferDatabaseTestBootstrap.open(withoutLocal,environment,()->{contexts.incrementAndGet();throw new AssertionError("Context must not start");});
            fail("Missing local file accepted");
        }catch(IllegalStateException expected){assertEquals(0,contexts.get());assertEquals(0,connections.get());}
    }
    @Test public void validatedEffectiveValuesArePinnedDuringRefresh(){
        Map<String,Object> override=new HashMap<>();override.put("jdbc.url",TransferDatabaseTestBootstrap.URL);
        environment.getPropertySources().addFirst(new MapPropertySource("systemOverride",override));
        ClassPathXmlApplicationContext context=TransferDatabaseTestBootstrap.open(base,local,environment,()->{
            contexts.incrementAndGet();override.put("jdbc.url","jdbc:mysql://localhost:3306/senzhi");
            return new ClassPathXmlApplicationContext(){
                @Override public void refresh(){assertEquals(TransferDatabaseTestBootstrap.URL,getEnvironment().getProperty("jdbc.url"));}
            };
        });
        context.close();assertEquals(1,contexts.get());assertEquals(0,connections.get());
    }
}
