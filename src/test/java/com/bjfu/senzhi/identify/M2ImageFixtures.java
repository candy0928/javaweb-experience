package com.bjfu.senzhi.identify;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;

/** 程序构造素材，原创几何图形，无第三方授权依赖。只验证传输和格式，不证明真实AI识别。 */
public final class M2ImageFixtures {
    private M2ImageFixtures() { }
    public static byte[] image(String format,int variant)throws IOException {
        BufferedImage image=new BufferedImage(160,120,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        try {
            g.setColor(Color.WHITE);g.fillRect(0,0,160,120);g.setColor(new Color(40,120,70));
            if(variant==1){g.fillOval(55,20,20,60);g.fillOval(75,35,30,20);g.drawLine(75,50,75,105);}
            else if(variant==3){for(int i=0;i<3;i++)g.fillRect(15+45*i,40,20,20);}
            else {g.fillOval(40,30,80,50);g.fillOval(105,20,25,25);g.fillRect(50,70,10,25);g.fillRect(100,70,10,25);}
            if(variant==2){g.setColor(Color.ORANGE);g.fillOval(55,45,10,10);}
        } finally {g.dispose();}
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        if(!ImageIO.write(image,format,out))throw new IOException("No image encoder");
        return out.toByteArray();
    }
    public static void main(String[] args)throws IOException {
        Path dir=Paths.get("D:/北林/学习/javaweb/课设/本地开发记录/2026-12-01/测试素材/M2").toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String[] names={"animal.jpg","plant.png","individual_query.png","individual_reference.png","uav_count.png"};
        int[] variants={0,1,2,2,3};
        for(int i=0;i<names.length;i++)writeNew(dir.resolve(names[i]),image(i==0?"jpeg":"png",variants[i]));
        writeNew(dir.resolve("invalid.jpg"),"not an image".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        writeNew(dir.resolve("empty.png"),new byte[0]);
        // Valid-format image with trailing padding: exceeds the confirmed 20MiB limit, rejected before decoding.
        byte[] original=image("png",1),large=new byte[20*1024*1024+1];System.arraycopy(original,0,large,0,original.length);
        writeNew(dir.resolve("oversized_20MiB_plus_1.png"),large);
        System.out.println("Local upload fixtures: "+dir+" (not in Git)");
    }
    private static void writeNew(Path p,byte[] bytes)throws IOException {
        if(!Files.exists(p))Files.write(p,bytes,StandardOpenOption.CREATE_NEW);
    }
}
