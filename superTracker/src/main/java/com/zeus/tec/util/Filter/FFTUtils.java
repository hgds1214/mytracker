package com.zeus.tec.util.Filter;

public class FFTUtils {

    public static Complex[] fft(Complex[] x) {

        int n = x.length;

        if (n == 1) return new Complex[]{x[0]};

        if (n % 2 != 0) {
            throw new IllegalArgumentException("FFT length must be power of 2");
        }

        Complex[] even = new Complex[n / 2];
        Complex[] odd = new Complex[n / 2];

        for (int k = 0; k < n / 2; k++) {
            even[k] = x[2 * k];
            odd[k] = x[2 * k + 1];
        }

        Complex[] q = fft(even);
        Complex[] r = fft(odd);

        Complex[] y = new Complex[n];

        for (int k = 0; k < n / 2; k++) {

            double kth = -2 * k * Math.PI / n;
            Complex wk = new Complex(Math.cos(kth), Math.sin(kth));

            y[k] = q[k].add(wk.mul(r[k]));
            y[k + n / 2] = q[k].sub(wk.mul(r[k]));
        }

        return y;
    }

    public static Complex[] ifft(Complex[] x) {

        int n = x.length;
        Complex[] conjugate = new Complex[n];

        for (int i = 0; i < n; i++) {
            conjugate[i] = new Complex(x[i].re, -x[i].im);
        }

        Complex[] y = fft(conjugate);

        Complex[] result = new Complex[n];
        for (int i = 0; i < n; i++) {
            result[i] = new Complex(y[i].re / n, -y[i].im / n);
        }

        return result;
    }

    public static int nextPowerOfTwo(int n) {
        int p = 1;
        while (p < n) p <<= 1;
        return p;
    }
}
