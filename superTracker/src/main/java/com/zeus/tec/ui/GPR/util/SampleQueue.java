package com.zeus.tec.ui.GPR.util;

import com.zeus.tec.model.leida.sampleTest.DataCache;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class SampleQueue {


    private final BlockingQueue<DataCache.SampleBean> queue
            =
            new LinkedBlockingQueue<>();



    public void push(DataCache.SampleBean bean){

        queue.offer(bean);

    }



    public DataCache.SampleBean poll(){

        return queue.poll();

    }


}

