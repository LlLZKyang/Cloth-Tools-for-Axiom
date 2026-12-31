package dev.clothaxiom;

import dev.clothaxiom.ClothMesh.V;

public final class WindTest {
    public static void main(String[] args){
        double dt=1.0/60;
        for(V wind:new V[]{new V(0,0,0),new V(8,0,0),new V(0,9.8,0),new V(0,0,-15),
                           new V(-13,15,7),new V(3,-8,-11)}){
            ClothMesh mesh=SculptTest.flat();
            V[] before=mesh.p.clone();
            mesh.step(dt,9.8,wind,.97,.4,6,null);
            V expected=wind.add(new V(0,-9.8,0)).mul(dt*dt);
            for(int i=0;i<before.length;i++){
                double error=mesh.p[i].sub(before[i]).sub(expected).length();
                if(!(error<1e-9))throw new AssertionError("wind "+wind+" error "+error);
            }
            mesh.pin(0,true);
            V fixed=mesh.p[0];
            mesh.step(dt,9.8,wind,.97,.4,6,null);
            if(!fixed.equals(mesh.p[0]))throw new AssertionError("pinned vertex moved");
        }
        System.out.println("PASS: XYZ wind, signed combinations, gravity cancellation and pins");
    }
}
