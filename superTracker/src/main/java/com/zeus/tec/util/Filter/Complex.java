package com.zeus.tec.util.Filter;

public class Complex {

    public double re;
    public double im;

    public Complex(double re, double im) {
        this.re = re;
        this.im = im;
    }

    public Complex add(Complex o) {
        return new Complex(re + o.re, im + o.im);
    }

    public Complex sub(Complex o) {
        return new Complex(re - o.re, im - o.im);
    }

    public Complex mul(Complex o) {
        return new Complex(
                re * o.re - im * o.im,
                re * o.im + im * o.re
        );
    }

    public Complex scale(double k) {
        return new Complex(re * k, im * k);
    }

    public double abs() {
        return Math.hypot(re, im);
    }
}
