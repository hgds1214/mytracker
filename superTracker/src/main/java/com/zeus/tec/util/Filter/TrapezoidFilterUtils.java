package com.zeus.tec.util.Filter;

public class TrapezoidFilterUtils
{


    public static float[] filter(
            float[] signal,
            TrapezoidFilterConfig config) {

        if (signal == null || signal.length == 0) {
            return new float[0];
        }


        int sourceLength = signal.length;

        int n = FFTUtils.nextPowerOfTwo(
                sourceLength
        );


        Complex[] input = new Complex[n];


        for (int i = 0; i < n; i++) {

            if (i < sourceLength) {

                input[i] =
                        new Complex(
                                signal[i],
                                0
                        );

            } else {

                input[i] =
                        new Complex(
                                0,
                                0
                        );
            }
        }


        Complex[] spectrum =
                FFTUtils.fft(input);


        double df =
                config.sampleRate / n;


        for (int i = 0; i < n; i++) {

            /*
             * FFT频率：
             *
             * 0 ... +fs/2
             * -fs/2 ... 0
             *
             * 使用绝对频率保证两边完全对称。
             */

            double frequency;

            if (i <= n / 2) {

                frequency = i * df;

            } else {

                frequency =
                        (n - i) * df;
            }


            double gain =
                    getTrapezoidGain(
                            frequency,
                            config
                    );


            spectrum[i] =
                    spectrum[i].scale(gain);
        }


        Complex[] result =
                FFTUtils.ifft(spectrum);


        float[] filtered =
                new float[sourceLength];


        for (int i = 0;
             i < sourceLength;
             i++) {

            filtered[i] =
                    (float) result[i].re;
        }


        return filtered;
    }


    public static double getTrapezoidGain(
            double frequency,
            TrapezoidFilterConfig config) {

        double f1 = config.getF1();
        double f2 = config.getF2();
        double f3 = config.getF3();
        double f4 = config.getF4();


        if (frequency <= f1)
            return 0;


        if (frequency < f2) {

            if (f2 <= f1)
                return 1;

            return (frequency - f1)
                    / (f2 - f1);
        }


        if (frequency <= f3)
            return 1;


        if (frequency < f4) {

            if (f4 <= f3)
                return 0;

            return (f4 - frequency)
                    / (f4 - f3);
        }


        return 0;
    }
}
