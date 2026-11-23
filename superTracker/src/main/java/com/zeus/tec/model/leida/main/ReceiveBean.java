package com.zeus.tec.model.leida.main;

import com.blankj.utilcode.util.ToastUtils;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

public class ReceiveBean {
    public volatile Boolean Status;
    public byte Sign;
    public String FileName;
    public int TotalLength;
    public int CurrentLength;
    public long StartTime;
    public int OutTime;
    public byte[] Data;
  // public ReentrantLock lock  = new ReentrantLock();
   // Condition condition;

    private Object LockObj = new Object();

    ///
    ///
    private final ReentrantLock lock = new ReentrantLock();

    // 对象创建时就初始化，不能放在 Get() 中。
    private final Condition condition = lock.newCondition();

    // 受 lock 保护。
    // true 表示本次请求已成功、超时或中断。
    private boolean finished = false;

    public ReceiveBean(byte Sign, int OutTime, String FileName)
    {
        this.Sign = Sign;
        this.OutTime = OutTime;
        Status = false;
        TotalLength = 0;
        CurrentLength = 0;
        this.FileName = FileName;
        this.Data = null;
        StartTime = System.currentTimeMillis();
    }
    //    region  旧接受器
//    public Boolean Get()
//    {
//         condition = lock.newCondition();
//         lock.lock();
//        if (!Status)
//        {
//            try
//            {
//                if(!Status)
//                {
//                    condition.await(2000,TimeUnit.MILLISECONDS);
//                }
//            }
//            catch (Exception ex)
//            {
//                ex.printStackTrace();
//                ToastUtils.showLong(ex.getMessage());
//                Status = false;
//            }
//            finally
//            {
//                lock.unlock();
//            }
//        }
//        return Status;
//    }

//    public void Set(byte[] data)
//    {
//        lock.lock();
//        try
//        {
//            this.Data = data;
//            this.Status = true;
//            condition.signalAll();
//        }
//        catch (Exception ex)
//        {
//            ToastUtils.showLong(ex.getMessage());
//        }
//        finally
//        {
//            lock.unlock();
//        }
//    }
//endregion
    /**
     * 等待当前请求完成。
     * 超时时间从进入本方法并取得锁后开始计算。
     */
    public Boolean Get() {
        lock.lock();
        try {
            long remainingNanos =
                    TimeUnit.MILLISECONDS.toNanos(800);

            while (!finished) {

                if (remainingNanos <= 0L) {
                    // 超时后关闭本次请求，忽略后续迟到结果。
                    finished = true;
                    Status = false;

                    condition.signalAll();
                    return false;
                }

                remainingNanos =
                        condition.awaitNanos(remainingNanos);
            }

            return Status;

        } catch (InterruptedException ex) {
            finished = true;
            Status = false;

            condition.signalAll();

            // 恢复中断状态，方便上层取消下载。
            Thread.currentThread().interrupt();
            return false;

        } finally {
            // 包括“应答先到达”的情况，都会释放锁。
            lock.unlock();
        }
    }

    public void Set(byte[] data) {
        lock.lock();
        try {
            // 忽略重复完成，以及超时后的迟到结果。
            if (finished) {
                return;
            }

            // 保存独立副本，防止外部复用接收缓冲区。
            // 保留原代码允许 null 的行为。
            Data = data == null
                    ? null
                    : Arrays.copyOf(data, data.length);

            Status = true;
            finished = true;

            condition.signalAll();

        } finally {
            lock.unlock();
        }
    }

}
