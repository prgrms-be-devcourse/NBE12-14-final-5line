package com.outpick.measurement;

import com.mysql.cj.MysqlConnection;
import com.mysql.cj.Query;
import com.mysql.cj.interceptors.QueryInterceptor;
import com.mysql.cj.log.Log;
import com.mysql.cj.protocol.Resultset;
import com.mysql.cj.protocol.ServerSession;
import java.util.Properties;
import java.util.concurrent.atomic.LongAdder;
import java.util.function.Supplier;

/** Times Connector/J top-level commands without ever reading SQL text or parameters. */
public final class DriverTimer implements QueryInterceptor {
    static final LongAdder count = new LongAdder();
    static final LongAdder nanos = new LongAdder();
    private final ThreadLocal<Long> begin = new ThreadLocal<>();

    @Override public QueryInterceptor init(MysqlConnection connection, Properties properties, Log log) { return this; }
    @Override public boolean executeTopLevelOnly() { return true; }
    @Override public <T extends Resultset> T preProcess(Supplier<String> sql, Query query) {
        begin.set(System.nanoTime());
        return null;
    }
    @Override public <T extends Resultset> T postProcess(Supplier<String> sql, Query query, T result, ServerSession server) {
        Long start = begin.get();
        begin.remove();
        if (start != null) {
            nanos.add(System.nanoTime() - start);
            count.increment();
        }
        return null;
    }
    @Override public void destroy() { begin.remove(); }
}
