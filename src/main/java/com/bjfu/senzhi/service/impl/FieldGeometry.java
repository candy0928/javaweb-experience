package com.bjfu.senzhi.service.impl;

import com.bjfu.senzhi.exception.BizException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;

/** WGS84局部调查区域几何。拒绝跨日期变更线/极区多边形，不混用GCJ02。 */
public final class FieldGeometry {
    private FieldGeometry() { }
    //提交的坐标的数值校验
    public static void coordinate(Double lon, Double lat) {
        if (lon == null || lat == null || !Double.isFinite(lon) || !Double.isFinite(lat)
                || Math.abs(lon) > 180 || Math.abs(lat) > 90)
            throw new BizException(422, "经纬度无效：longitude −180~180，latitude −90~90");
    }
    public static double distance(double lon1, double lat1, double lon2, double lat2) {
        double a=Math.pow(Math.sin(Math.toRadians(lat2-lat1)/2),2)
                +Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))
                *Math.pow(Math.sin(Math.toRadians(lon2-lon1)/2),2);
        return 6371008.8*2*Math.asin(Math.sqrt(Math.min(1,a)));
    }
    public static List<double[]> points(String json, boolean polygon) {
        try {
            JsonNode a=new ObjectMapper().readTree(json);
            if (!a.isArray() || a.size() < (polygon?4:2) || a.size()>1000) throw new IllegalArgumentException();
            List<double[]> p=new ArrayList<>();
            for (JsonNode n:a) {
                if (!n.isArray() || n.size()!=2 || !n.get(0).isNumber() || !n.get(1).isNumber()) throw new IllegalArgumentException();
                double x=n.get(0).asDouble(),y=n.get(1).asDouble(); coordinate(x,y);p.add(new double[]{x,y});
            }
            for (int i=1;i<p.size();i++) if (Math.abs(p.get(i)[0]-p.get(0)[0])>10 || Math.abs(p.get(i)[1]-p.get(0)[1])>10)
                throw new BizException(422,"仅支持经纬跨度不超过10度的局部调查范围");
            if (polygon) {
                if (!Arrays.equals(p.get(0),p.get(p.size()-1))) throw new IllegalArgumentException();
                double area=0;
                for(int i=0;i<p.size()-1;i++) {
                    if(Arrays.equals(p.get(i),p.get(i+1))) throw new IllegalArgumentException();
                    area+=p.get(i)[0]*p.get(i+1)[1]-p.get(i+1)[0]*p.get(i)[1];
                    for(int j=i+2;j<p.size()-1;j++) {
                        if(i==0 && j==p.size()-2) continue;
                        if(intersects(p.get(i),p.get(i+1),p.get(j),p.get(j+1))) throw new IllegalArgumentException();
                    }
                }
                if(Math.abs(area)<1e-12) throw new IllegalArgumentException();
            }
            return p;
        } catch(BizException e) {throw e;} catch(Exception e) {
            throw new BizException(422,polygon?"边界须为闭合、无自交且有面积的WGS84坐标数组":"样线须为至少两个有效WGS84坐标的数组");
        }
    }
    private static double cross(double[] a,double[] b,double[] c) {return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);}
    private static boolean on(double[] a,double[] b,double[] p) {
        return Math.abs(cross(a,b,p))<1e-10 && p[0]>=Math.min(a[0],b[0])-1e-10 && p[0]<=Math.max(a[0],b[0])+1e-10
                && p[1]>=Math.min(a[1],b[1])-1e-10 && p[1]<=Math.max(a[1],b[1])+1e-10;
    }
    private static boolean intersects(double[] a,double[] b,double[] c,double[] d) {
        return cross(a,b,c)*cross(a,b,d)<0 && cross(c,d,a)*cross(c,d,b)<0 || on(a,b,c)||on(a,b,d)||on(c,d,a)||on(c,d,b);
    }
    public static boolean inside(List<double[]> poly,double x,double y) {
        boolean in=false; double[] p={x,y};
        for(int i=0;i<poly.size()-1;i++) {
            double[] a=poly.get(i),b=poly.get(i+1);
            if(on(a,b,p)) return true;
            if((a[1]>y)!=(b[1]>y) && x<(b[0]-a[0])*(y-a[1])/(b[1]-a[1])+a[0]) in=!in;
        }
        return in;
    }
    /** 切分线段与父边界所有交点，逐段检查；不能只检查端点（凹多边形）。 */
    public static void contained(List<double[]> parent,List<double[]> path) {
        for(double[] p:path) if(!inside(parent,p[0],p[1])) throw new BizException(422,"点位/范围/样线越出授权边界");
        for(int k=1;k<path.size();k++) {
            double[] a=path.get(k-1),b=path.get(k); List<Double> ts=new ArrayList<>(Arrays.asList(0d,1d));
            double dx=b[0]-a[0],dy=b[1]-a[1];
            for(int i=1;i<parent.size();i++) {
                double[] c=parent.get(i-1),d=parent.get(i);double ex=d[0]-c[0],ey=d[1]-c[1],den=dx*ey-dy*ex;
                if(Math.abs(den)<1e-15) continue;
                double t=((c[0]-a[0])*ey-(c[1]-a[1])*ex)/den;
                double u=((c[0]-a[0])*dy-(c[1]-a[1])*dx)/den;
                if(t>0&&t<1&&u>=0&&u<=1) ts.add(t);
            }
            Collections.sort(ts);
            for(int i=1;i<ts.size();i++) {double t=(ts.get(i-1)+ts.get(i))/2;
                if(!inside(parent,a[0]+dx*t,a[1]+dy*t)) throw new BizException(422,"边/样线穿越范围外部");}
        }
    }
}
