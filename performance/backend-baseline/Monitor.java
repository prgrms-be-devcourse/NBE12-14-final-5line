import com.sun.tools.attach.VirtualMachine;
import java.lang.management.*;
import javax.management.*;
import javax.management.remote.*;
import java.util.*;
import java.nio.file.*;

class Monitor {
    public static void main(String[] args) throws Exception {
        java.rmi.server.RMISocketFactory.setSocketFactory(new java.rmi.server.RMISocketFactory() {
            public java.net.Socket createSocket(String host, int port) throws java.io.IOException {
                return new java.net.Socket(java.net.InetAddress.getLoopbackAddress(),port);
            }
            public java.net.ServerSocket createServerSocket(int port) throws java.io.IOException {
                return new java.net.ServerSocket(port,5,java.net.InetAddress.getLoopbackAddress());
            }
        });
        var vm = VirtualMachine.attach(args[0]);
        var address = vm.startLocalManagementAgent();
        vm.detach();
        try (var connector = JMXConnectorFactory.connect(new JMXServiceURL(address))) {
            var server = connector.getMBeanServerConnection();
            var memory = ManagementFactory.newPlatformMXBeanProxy(server, ManagementFactory.MEMORY_MXBEAN_NAME, MemoryMXBean.class);
            var gc = ManagementFactory.getPlatformMXBeans(server, GarbageCollectorMXBean.class);
            var os = ManagementFactory.newPlatformMXBeanProxy(server, ManagementFactory.OPERATING_SYSTEM_MXBEAN_NAME, com.sun.management.OperatingSystemMXBean.class);
            var pool = server.queryNames(new ObjectName("com.zaxxer.hikari:type=Pool (*)"), null).iterator().next();
            System.out.println("epoch_ms,process_cpu_ns,heap_used_bytes,heap_max_bytes,gc_count,gc_ms,active,idle,waiting");
            int congested = 0;
            while (!Files.exists(Path.of(args[1], "monitor.stop"))) {
                var heap = memory.getHeapMemoryUsage();
                int waiting = (Integer) server.getAttribute(pool,"ThreadsAwaitingConnection");
                int active = (Integer) server.getAttribute(pool,"ActiveConnections");
                System.out.printf("%d,%d,%d,%d,%d,%d,%d,%d,%d%n",System.currentTimeMillis(),os.getProcessCpuTime(),heap.getUsed(),heap.getMax(),gc.stream().mapToLong(GarbageCollectorMXBean::getCollectionCount).sum(),gc.stream().mapToLong(GarbageCollectorMXBean::getCollectionTime).sum(),active,server.getAttribute(pool,"IdleConnections"),waiting);
                congested = waiting >= 5 || heap.getUsed() > heap.getMax()*.93 ? congested+1 : 0;
                if (congested>=3) Files.writeString(Path.of(args[1],"pressure.stop"),"sustained pool queue or heap pressure");
                Thread.sleep(1000);
            }
        }
    }
}
