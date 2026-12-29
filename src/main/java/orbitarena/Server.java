package orbitarena;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public final class Server implements AutoCloseable {
    private final ServerSocket listener;
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor();
    private final Map<Integer, Peer> peers = new ConcurrentHashMap<>();
    private final Arena arena = new Arena(new Random());
    private int serial;

    Server(int port, String bind) throws IOException {
        listener = new ServerSocket(port, 32, InetAddress.getByName(bind));
    }

    int port() { return listener.getLocalPort(); }

    void start() {
        timer.scheduleAtFixedRate(this::step, 0, 30, TimeUnit.MILLISECONDS);
        Thread.ofPlatform().start(() -> {
            while (!listener.isClosed()) {
                try {
                    Socket socket = listener.accept();
                    if (peers.size() >= 32) { socket.close(); continue; }
                    Peer peer = new Peer(++serial, socket);
                    peers.put(peer.id, peer);
                    if (listener.isClosed()) peer.close();
                    else Thread.startVirtualThread(peer::run);
                } catch (IOException e) {
                    if (!listener.isClosed()) System.err.println(e.getMessage());
                }
            }
        });
    }

    private void step() {
        var connected = new TreeMap<>(peers);
        arena.players.keySet().retainAll(connected.keySet());
        if (connected.isEmpty()) return;
        connected.keySet().forEach(arena::join);
        arena.step(id -> connected.get(id).mask);
        String frame = arena.snapshot();
        for (Peer peer : connected.values()) {
            // 只积压最新一帧。慢客户端不会阻塞模拟线程。
            if (!peer.frames.offer(frame)) {
                peer.frames.poll();
                peer.frames.offer(frame);
            }
        }
    }

    private final class Peer {
        final int id;
        final Socket socket;
        final BlockingQueue<String> frames = new ArrayBlockingQueue<>(1);
        volatile int mask;

        Peer(int id, Socket socket) {
            this.id = id;
            this.socket = socket;
        }

        void run() {
            Thread writer = Thread.startVirtualThread(() -> {
                try (var out = new DataOutputStream(socket.getOutputStream())) {
                    out.writeInt(id);
                    while (!socket.isClosed()) out.writeUTF(frames.take());
                } catch (IOException | InterruptedException ignored) {
                    close();
                }
            });
            try (var in = socket.getInputStream()) {
                socket.setTcpNoDelay(true);
                socket.setSoTimeout(5000);
                for (int code; (code = in.read()) >= 0 && code <= 31;) mask = code;
            } catch (IOException ignored) {
                // 断开或心跳超时
            } finally {
                writer.interrupt();
                close();
            }
        }

        void close() {
            peers.remove(id, this);
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    public void close() throws IOException {
        listener.close();
        timer.shutdownNow();
        peers.values().forEach(Peer::close);
    }

    public static void main(String[] args) throws IOException {
        var server = new Server(args.length > 0 ? Integer.parseInt(args[0]) : 9527,
                args.length > 1 ? args[1] : "127.0.0.1");
        server.start();
        System.out.println("OrbitArena · TCP " + server.port());
    }
}
