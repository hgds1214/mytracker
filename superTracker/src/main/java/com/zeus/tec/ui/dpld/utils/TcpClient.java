package com.zeus.tec.ui.dpld.utils;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class TcpClient {

    private Socket socket;
    private InputStream inputStream;
    private OutputStream outputStream;

    private String host;
    private int port;

    private volatile boolean isRunning = false;

    private Thread receiveThread;

    private TcpClientListener listener;

    public TcpPacketParser packetParser = new TcpPacketParser();

    public TcpClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /**
     * 设置监听回调
     */
    public void setListener(TcpClientListener listener) {
        this.listener = listener;
    }

    /**
     * 连接服务器
     */
    public void connect() {
        new Thread(() -> {
            try {
                socket = new Socket(host, port);

                // 可选：设置读取超时时间
                socket.setSoTimeout(5000);

                inputStream = socket.getInputStream();
                outputStream = socket.getOutputStream();

                isRunning = true;

                if (listener != null) {
                    listener.onConnected();
                }

                startReceiveThread();

            } catch (Exception e) {
                if (listener != null) {
                    listener.onError("主机连接失败：" + e.getMessage(), e);
                }
            }
        }).start();
    }

    /**
     * 启动接收线程
     */
    private void startReceiveThread() {
        receiveThread = new Thread(() -> {
            byte[] buffer = new byte[65536];//

            while (isRunning && socket != null && socket.isConnected()) {
                try {
                    int len = inputStream.read(buffer);

                    if (len == -1) {
                        // 服务端断开
                        disconnect();
                        break;
                    }
                    if (len > 0) {
                        byte[] receiveData = new byte[len];
                        System.arraycopy(buffer, 0, receiveData, 0, len);
                        packetParser.receive(receiveData);
                    }
                    ///



                } catch (SocketTimeoutException e) {
                    // 读取超时，不一定是异常，可以继续等待
                } catch (Exception e) {
                    if (isRunning && listener != null) {
                        listener.onError("主机接收数据异常：" + e.getMessage(), e);
                    }
                    disconnect();
                    break;
                }
            }
        });

        receiveThread.start();
    }

    /**
     * 发送字符串
     */
    public void send(String message) {
        if (message == null) {
            return;
        }

        send(message.getBytes());
    }

    private static final int FRAME_HEAD = 0xAA;

    /**
     * 构建发送帧
     *
     * 对应 C#:
     * lb.InsertRange(0, BitConverter.GetBytes((ushort)(lb.Count + 2)));
     * lb.Insert(0, (byte)cmd);
     * lb.Insert(0, 0xAA);
     *
     * UInt16 crc = crc16.Crc16(lb);
     * lb.Add((byte)(crc));
     * lb.Add((byte)(crc >> 8));
     */
    public static byte[] sendFrame(int cmd, byte[] payload) {
        if (payload == null) {
            payload = new byte[0];
        }

        if (cmd < 0 || cmd > 0xFF) {
            throw new IllegalArgumentException("cmd必须在0~255之间");
        }

        int len = payload.length + 2;

        if (len > 0xFFFF) {
            throw new IllegalArgumentException("数据长度超过ushort范围");
        }

        /*
         * 不含CRC部分：
         * AA + CMD + LEN_L + LEN_H + payload
         */
        ByteBuffer buffer = ByteBuffer.allocate(1 + 1 + 2 + payload.length);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        buffer.put((byte) FRAME_HEAD);
        buffer.put((byte) (cmd & 0xFF));

        // 等价于 C# BitConverter.GetBytes((ushort)(lb.Count + 2))
        buffer.putShort((short) (len & 0xFFFF));

        buffer.put(payload);

        byte[] frameWithoutCrc = buffer.array();

        // 对当前数据计算CRC
        int crc = Crc16.calc(frameWithoutCrc);

        /*
         * 最终帧：
         * AA CMD LEN_L LEN_H DATA CRC_L CRC_H
         */
        ByteBuffer finalBuffer = ByteBuffer.allocate(frameWithoutCrc.length + 2);
        finalBuffer.order(ByteOrder.LITTLE_ENDIAN);

        finalBuffer.put(frameWithoutCrc);

        // C#:
        // lb.Add((byte)(crc));
        // lb.Add((byte)(crc >> 8));
        finalBuffer.put((byte) (crc & 0xFF));
        finalBuffer.put((byte) ((crc >> 8) & 0xFF));

        return finalBuffer.array();
    }

    public static String bytesToHex(byte[] data) {
        if (data == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        for (byte b : data) {
            sb.append(String.format("%02X ", b & 0xFF));
        }

        return sb.toString().trim();
    }

    /**
     * 发送字节数组
     */
    public synchronized void send(byte[] data) {
        if (!isConnected()) {
            if (listener != null) {
                listener.onError("主机未连接，请先连接主机", null);
            }
            return;
        }

        new Thread(() -> {
            try {
                outputStream.write(data);
                outputStream.flush();
                if (listener != null) {
                    listener.onSendSuccess(data);
                }
            } catch (IOException e) {
                if (listener != null) {
                    listener.onError("主机发送数据失败：" + e.getMessage(), e);
                }
            }
        }).start();
    }

    /**
     * 判断是否连接
     */
    public boolean isConnected() {
        return socket != null
                && socket.isConnected()
                && !socket.isClosed()
                && outputStream != null;
    }

    /**
     * 断开连接
     */
    public void disconnect() {
        isRunning = false;

        try {
            if (inputStream != null) {
                inputStream.close();
                inputStream = null;
            }

            if (outputStream != null) {
                outputStream.close();
                outputStream = null;
            }

            if (socket != null) {
                socket.close();
                socket = null;
            }

            if (listener != null) {
                listener.onDisconnected();
            }

        } catch (IOException e) {
            if (listener != null) {
                listener.onError("TCP断开连接异常：" + e.getMessage(), e);
            }
        }
    }

    /**
     * TCP回调接口
     */
    public interface TcpClientListener {

        /**
         * 连接成功
         */
        void onConnected();

        /**
         * 断开连接
         */
        void onDisconnected();

        /**
         * 接收到数据
         */
        void onReceive(byte[] data);

        /**
         * 发送成功
         */
        void onSendSuccess(byte[] data);

        /**
         * 异常
         */
        void onError(String message, Exception e);
    }
}
