package com.zeus.tec.ui.GPR.util;

import com.zeus.tec.model.leida.sampleTest.DataCache.SampleBean;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class SampleQueueManager {


    private BlockingQueue<SampleBean> queue = new LinkedBlockingQueue<>();
    public long traceCount=0;
    private static SampleQueueManager instance;

    public static SampleQueueManager getInstance(){
        if(instance==null)
            instance= new SampleQueueManager();
        return instance;
    }

    public void push(SampleBean bean){
        queue.offer(bean);

    }

    public List<SampleBean> pollSamples(){

        List<SampleBean> list= new ArrayList<>();

        queue.drainTo(list);

        traceCount+=list.size();

        return list;
    }



    public long getTotalCount(){

        return traceCount;

    }



}


