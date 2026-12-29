package com.febihub.ilmek

// ===== Gölgelendiriciler (GLSL ES 3.00) =====
// uW: yüz değiştirme dalgası (yarıçap, eski yüz, yeni yüz, merkez z) | uC: bükülme x,y, zaman, kat edilen yol
// uP: oyuncu | uB: desen A, desen B, diyar sınırı, dokuma ufku | uS: ışık ve gök | uA: yol renkleri | uH: yırtıklar
object Golge {
const val BAS = "#version 300 es\nprecision highp float;precision highp int;precision mediump sampler2D;\n"
const val GC = """uniform mat4 uV,uL;uniform vec3 uE,uS[10];uniform vec4 uW,uC,uP,uB;
const vec3 L=vec3(-.5,.76,-.415);
float sw(float z){return clamp((uW.x-abs(z-uW.w))/9.,0.,1.);}
float sd(float z){return mix(uW.y,uW.z,smoothstep(0.,1.,sw(z)));}
float und(float z){z+=uC.w;return sin(z*.07)*.4+sin(z*.031+1.)*.6;}
float dsp(float z){float q=(abs(z-uW.w)-uW.x)/4.;return und(z)+1.2*exp(-q*q);}
vec3 bend(vec3 p){float d=max(p.z+10.,0.);d*=d;p.x+=uC.x*d;p.y-=uC.y*d;return p;}
float ter(vec2 p){float z=p.y+uC.w,m=sd(p.y)*3.,n=sin(p.x*.11+sin(z*.023+m)*2.+m)*sin(z*.045+m*2.)+.5*sin(p.x*.23-z*.09+m);
return -8.+smoothstep(3.,24.,abs(p.x))*(9.+4.*n)*(1.-.85*sin(sw(p.y)*3.14159));}
float h1(vec2 p){vec3 q=fract(p.xyx*.1031);q+=dot(q,q.yzx+33.33);return fract((q.x+q.y)*q.z);}
float ns(vec2 p){vec2 i=floor(p),f=fract(p);f*=f*(3.-2.*f);return mix(mix(h1(i),h1(i+vec2(1,0)),f.x),mix(h1(i+vec2(0,1)),h1(i+1.),f.x),f.y);}
"""
// parça gölgelendiricilerin ortak ışığı: gölge, kabartma, keçe tüyü, sis
const val GF = GC + """uniform highp sampler2DShadow uSh;in vec3 vW,vQ;out vec4 o;
float shg(vec3 w){vec3 q=(uL*vec4(w,1.)).xyz*.5+.5;if(q.x<.01||q.x>.99||q.y<.01||q.y>.99||q.z>1.)return 1.;q.z-=.0014;
vec2 e=1.3/vec2(textureSize(uSh,0));
return .25*(texture(uSh,q+vec3(-e.x,-e.y*.4,0))+texture(uSh,q+vec3(e.x*.4,-e.y,0))+texture(uSh,q+vec3(e.x,e.y*.4,0))+texture(uSh,q+vec3(-e.x*.4,e.y,0)));}
// yolun ve tepelerin üstünden ağır ağır geçen bulut gölgeleri
float shd(vec3 w){return shg(w)*mix(.5,1.,smoothstep(.36,.6,ns(vec2(w.x+uC.z*1.5,w.z+uC.w)*.042)));}
vec3 bmp(vec3 N,float h){vec3 a=dFdx(vW),b=dFdy(vW),r=cross(b,N),s=cross(N,a);float d=dot(a,r);return normalize(abs(d)*N-sign(d)*(dFdx(h)*r+dFdy(h)*s));}
vec3 lit(vec3 c,vec3 N,vec3 V,float s,float z,float k){
vec3 a=mix(uS[2],uS[3],k),u=mix(uS[0],uS[1],k);float f=1.-abs(dot(N,V));
return c*(mix(mix(uS[4],uS[5],k),a,N.y*.5+.5)+u*s*clamp(dot(N,L)*.8+.2,0.,1.))+z*f*f*f*(c*.6+.12)*(a+u*.4*s);}
vec4 fin(vec3 c,float a,float k){float d=length(vQ)*.0076;c=mix(c,mix(uS[6]*1.25,uS[7],k),1.-exp(-d*d*d));
c=c*(2.51*c+.03)/(c*(2.43*c+.59)+.14);return vec4(pow(clamp(c,0.,1.),vec3(.4545)),a);}
"""
// nesneler: yüzü etkin olmayanlar yola yatıp tebeşir çizimine döner
const val VO = GC + """layout(location=0)in vec3 p;layout(location=1)in vec3 n;layout(location=2)in vec4 c;layout(location=3)in vec2 u;
layout(location=4)in vec4 A;layout(location=5)in vec4 B;layout(location=6)in vec4 C;layout(location=7)in vec4 D;layout(location=8)in vec4 E;
uniform vec3 uY[4];out vec3 vW,vQ,vN,vC,vL;out vec4 vF;flat out vec3 vM;
void main(){vec4 q=vec4(p,1);vec3 w=vec3(dot(A,q),dot(B,q),dot(C,q)),
s=vec3(dot(vec3(A.x,B.x,C.x),vec3(A.x,B.x,C.x)),dot(vec3(A.y,B.y,C.y),vec3(A.y,B.y,C.y)),dot(vec3(A.z,B.z,C.z),vec3(A.z,B.z,C.z))),m=n/max(s,1e-6),
N=normalize(vec3(dot(A.xyz,m),dot(B.xyz,m),dot(C.xyz,m)));
float f=0.,h=w.y,fc=abs(N.z),wo=E.w<.5?smoothstep(uB.w+7.,uB.w-3.,E.x):1.;w.y*=wo;
if(D.w<1.5){
float k=(uW.x-abs(E.x-uW.w))/9.,a=abs(D.w-uW.y)<.5?1.:0.,b=abs(D.w-uW.z)<.5?1.:0.,
e=k<=0.?0.:b>a?1.-exp(-4.5*k)*cos(k*6.):min(1.,k*1.5),t=mix(a,b,e);
if(E.w<.5){f=max(1.-t,smoothstep(-2.5,-6.,E.x));
float g=f*1.5708,z=(w.z-E.x)*mix(1.,.02,clamp(f,0.,1.)),y=w.y;
w.y=y*cos(g)-z*sin(g)+.035*f;w.z=E.x-(E.y-y)*sin(g)*1.7+z*cos(g);N.yz=vec2(N.y*cos(g)-N.z*sin(g),N.y*sin(g)+N.z*cos(g));}
else w.y*=max(t,0.);}
w.y+=E.w>.5&&E.w<1.5?ter(vec2(E.y,E.x)):dsp(w.z);
vW=w;vN=N;vC=c.rgb;vL=p;if(c.w>19.5){int b=int(c.w-19.5);vC=(E.z>8.?uY[b]:D.rgb*(.8+.13*float(b)))*c.r;}else if(c.w>9.5)vC*=D.rgb;
vM=vec3(c.w>19.5?10.:mod(c.w,10.),E.z,D.w);vF=vec4(clamp(f,0.,1.),h,u);vL=c.w==1.||c.w==11.||mod(c.w,10.)==7.?vec3(u,fc):p;
vQ=bend(w)-uE;
#ifdef S
gl_Position=f>.8||wo<.1?vec4(2):uL*vec4(w,1);
#else
gl_Position=wo<.01?vec4(2):uV*vec4(vQ+uE,1);
#endif
vN=f>.01?mix(N,vec3(fc,1,0),clamp(f*2.-1.,0.,1.)):N;}"""
const val VS = "#define S\n" + VO
const val FB = "out vec4 o;void main(){o=vec4(1);}"
const val FO = GF + """in vec3 vN,vC,vL;in vec4 vF;flat in vec3 vM;uniform vec3 uY[4];
void main(){float k=sd(vW.z),h=0.,fz=.7,gl=0.,al=1.;vec3 N=normalize(vN),V=normalize(-vQ),c=vC,x=vec3(0);int m=int(vM.x+.5);
if(m==1){float s=vL.y*58.+vL.x,a=1.-smoothstep(.7,2.2,fwidth(s));h=sin(s)*.5+.5;c*=mix(.86,.55+.6*h,a);h*=.013*a;}
else if(m==7){vec2 q=vec2(vL.x*2.546,vL.y*6.5);float fx=fract(q.x)-.5,v=q.y+abs(fx)*1.3,r=floor(v),a=1.-smoothstep(.4,1.2,fwidth(q.y));
h=sin(fract(v)*3.1416)*(1.-2.*abs(abs(fx)-.25));if(mod(r,5.)<1.)c=mix(c,vec3(.9,.86,.78),.85);c*=mix(.85,.45+.75*h,a);h*=.05*a;}
else if(m==6){vec3 n=normalize(vL),ax;float d=0.,b=9.;int i=0;
for(;i<7;i++){ax=i==0?vec3(.2,.95,.24):i==1?vec3(.85,-.3,.43):i==2?vec3(-.55,.45,.7):i==3?vec3(.62,.62,-.48):i==4?vec3(-.75,.2,-.62):i==5?vec3(.1,-.5,.86):vec3(.99,.1,-.1);
d=dot(n,ax);if(abs(d)<.3){b=abs(d);break;}}
float s=d*30.,a=1.-smoothstep(.7,2.4,fwidth(s));h=sin(s)*.5+.5;
c=vM.y>8.?uY[i-i/3*3]:vC*(.8+.13*float(i-i/3*3));c*=mix(.86,.5+.65*h,a)*mix(1.,.55,smoothstep(.22,.3,b));h=(h*.02*a-smoothstep(.2,.3,b)*.03);}
else if(m==10){// tek tek sarılmış iplik telleri: iki katlı büküm
float s=vF.w*314.159+vF.z*2.,a=1.-smoothstep(.7,2.4,fwidth(s));h=sin(s)*.5+.5;c*=mix(.9,.62+.55*h,a)*(.32+.78*smoothstep(.93,1.1,length(vL)));c*=.92+.16*ns(vec2(vF.w*90.,vF.z*1.5));h*=.008*a;fz=1.15;}
else if(m==9){float n=ns(vL.xy*13.+vL.z*17.)*.6+ns(vL.yz*27.+vL.x*9.)*.4;c*=.55+.75*n;h=n*.05;fz=1.4;}
else if(m==4)c*=.8+.25*ns(vec2(vL.y*26.+vL.x*3.,vL.z*4.));
else if(m==8){float t=abs(vL.x)*5.,q=fract(t),r=floor(t+.02);vec3 y=mod(floor(t/5.),2.)<1.?c:c*vec3(1.05,.95,.75);float g=mod(r,5.)<1.?.75:.35,w=fwidth(t);
c=mix(y,vec3(.05,.03,.04),smoothstep(.12+w,.12,q)*step(vL.y,.35+g)*(1.-smoothstep(.4,1.,w)));fz=.2;}
if(vM.y<0.&&m==2){vec2 q=vec2(atan(vL.z,vL.x)*3.5,vL.y*8.);q.x+=.5*mod(floor(q.y),2.);h=-.03*smoothstep(.34,.12,length(fract(q)-.5))*step(.2,vL.y);}
float s=shd(vW),ao=mix(.55,1.,smoothstep(-.1,.8,vF.y));if(h!=0.)N=bmp(N,h);
if(m==2){vec3 R=reflect(-V,N);float e=R.y*.5+.5+.12*sin(R.x*5.+R.z*3.);
c*=mix(mix(vec3(.13,.1,.12),mix(uS[6],uS[7],k)*1.5,smoothstep(.35,.62,e)),mix(uS[8],uS[9],k)*1.3,smoothstep(.62,.95,e))*(.5+.5*s)*ao+mix(uS[0],uS[1],k)*(.18*max(dot(N,L),0.)*s);
c+=mix(uS[0],uS[1],k)*pow(max(dot(R,L),0.),40.)*1.4*s;}
else{c=lit(c,N,V,s,fz*float(m!=3),k)*ao;
if(m==3){vec3 R=reflect(-V,N);float f=pow(1.-max(dot(N,V),0.),4.);c+=mix(uS[8],uS[9],k)*f*.55+mix(uS[0],uS[1],k)*(pow(max(dot(R,L),0.),50.)*1.3*s+.05*smoothstep(.55,.6,R.y));}}
if(vM.y>0.&&vM.y<8.||m==5)c+=vC*(m==5?1.1:vM.y*(.25+1.1*k));
if(vM.y>8.&&(m==6||m==10))c+=c*k*.5;
float rl=1.-max(dot(N,V),0.);c+=k*rl*rl*vec3(.07,.12,.34)*step(vM.z,1.5)+(1.-k)*rl*rl*rl*uS[0]*(.1+.14*s)*max(N.y+.55,0.)*(c+.12);
if(vF.x>.02){float w=fwidth(vW.x+vW.z)*2.4,q=abs(fract((vW.x+vW.z)*2.4)-.5)*2.,t=mix(smoothstep(.45-w,.45+w,q),.5,smoothstep(.4,1.,w));
float e=max(t*.5,smoothstep(.8,.45,vN.x));vec3 g=mix(vec3(1.2,1.18,1.1),vec3(.45,1.35,1.3),k)*(.75+.35*ns(vW.xz*24.+vec2(0,uC.w)));
c=mix(c,mix(mix(vec3(.05,.04,.1),vec3(.01,.01,.05),k),g,e),vF.x);al=mix(1.,(.62+.38*e)*smoothstep(-7.,-1.,vW.z),vF.x);}
o=fin(c,al,k);}"""
// yol: dokunan kumaş
const val VP = GC + """layout(location=0)in vec2 p;out vec3 vW,vQ;void main(){float z=-13.+p.y*(.25+.75*p.y)*150.;vec3 w=vec3(p.x*4.3,0,z);vec2 d=w.xz-vec2(uP.x,0);
w.y=dsp(z)-uP.z*exp(-dot(d,d)*.7);vW=w;w=bend(w);vQ=w-uE;gl_Position=uV*vec4(w,1);}"""
const val FP = GF + """uniform vec3 uA[20];uniform vec4 uH[8];
float dsh(float a,float w,float z,float f){return step(abs(a),w)*step(fract(z*f),.7);}
vec3 pat(vec2 p,int t,int o){int X=int(floor(p.x*8.))+32,Z=int(floor(p.y*8.))+1024,e=X<32?31-X:X-32,l=(X+8)%16;float ax=abs(p.x);vec3 c=uA[o];
if(t==0){
if(e>23){int j=abs(Z%12-6),a=e-24;return a==0||a==5?uA[o+3]:a<j?uA[o+2]:uA[o+1];}
int s=Z%128;float a=abs(float(l)-7.5);
if(s<8||s>63&&s<72){int r=s%64%8;return r==0||r==7?uA[o+3]:r==1||r==6?uA[o+1]:abs(X%8-4)>r-2?uA[o+2]:uA[o+4];}
if(s<64){float b=abs(float((s-8)%28)-13.5);int d=int(floor(a/1.5)+floor(b/2.));return d<1?uA[o+3]:d<2?uA[o+1]:d<4?uA[o+2]:d<5?uA[o+1]:d<8?c:uA[o+4];}
float b=abs(float((s-72)%28)-13.5);
if(a<1.&&b<11.5||b>9.&&b<11.5&&a<7.||a>5.&&a<7.&&b>3.&&b<11.5||b>3.&&b<5.&&a>2.&&a<7.||a>2.&&a<4.&&b>3.&&b<7.5)return uA[o+3];
return a+b<2.5?uA[o+2]:a<1.?uA[o+1]:mix(c,uA[o+1],.55);}
if(t==1){c=mix(c,uA[o+1],ns(p*vec2(.9,.3)));c*=.78+.4*smoothstep(.15,.55,fract((p.x+p.y*.55)*9.));c=mix(c,uA[o+3],.3*step(.88,h1(floor(p*vec2(24.,15.)))));
float s=mod(p.y,16.);if(s<1.1)c*=.72+.4*smoothstep(0.,.25,abs(s-.55));
c=mix(c,uA[o+2],max(max(dsh(abs(ax-1.)-.08,.024,p.y,2.),dsh(abs(ax-3.35)-.1,.026,p.y,2.)),dsh(abs(s-.55)-.32,.03,p.x,2.)));
if(length(vec2(abs(ax-1.),s-.55))<.17)c=uA[o+4];return c;}
if(t==2){float q=p.x*4.,f=abs(fract(q)-.5),v=p.y*5.+f*1.2;int C=int(floor(q))+128,R=int(floor(v))+640,s=R%36,i=abs(C%8-4),j=abs(s-9);
bool w=s<19?(j<5&&(i==0||j==0||i==j)&&i<4&&i+j>0||j==8):s<26?abs((s-19)-i)<1:s==27||s==34||s>28&&s<33&&(C+R)%2==0;
c=w?uA[o+3]:s>27&&s<34?uA[o+2]:s>18&&s<26?uA[o+1]:c;if(ax>3.)c=(C+R/2)%2==0?uA[o+3]:uA[o+2];
return c*(.5+.62*sin(fract(v)*3.1416)*(1.-1.6*abs(f-.25)));}
if(t==3){vec2 q=vec2(mod(p.x+3.,2.)-1.,mod(p.y,2.4)-1.2);if(ax>3.)q=vec2(ax-3.38,mod(p.y,.8)-.4)*2.6;float r=length(q),a=atan(q.y,q.x),w=9.;
w=min(w,abs(r-.86-.07*cos(a*12.)));w=min(w,abs(r-.7));w=min(w,abs(r-.42-.16*cos(a*6.)));w=min(w,abs(r-.16));if(r>.42&&r<.7)w=min(w,abs(sin(a*12.))*.05);
if(r>.92){vec2 g=abs(fract(vec2(p.x+p.y,p.x-p.y)*2.5)-.5);w=min(w,min(g.x,g.y)*.35);}
return mix(uA[o+3],mix(c,uA[o+1],ns(p*1.5)),smoothstep(.022,.045,w));}
if(t==5){vec2 q=p*3.4,g=vec2(0),e=g;for(int i=-1;i<2;i++){float j=floor(q.y*2.)+float(i),x=.5*mod(j,2.);g=vec2(floor(q.x-x+.5),j);e=q-vec2(g.x+x,j*.5);if(dot(e,e)<.38)break;}
float r=length(e)/.62,w=h1(g),s=sin(g.x*.5+sin(g.y*.09)*2.2)+sin(g.y*.21);c=mix(s>.35?uA[o+1]:c,uA[o+4],step(.93,w));if(ax>3.)c=(mod(g.y,6.)<3.?uA[o+2]:uA[o+1])*.8;
c*=(.72+.5*w)*mix(1.12,.45,smoothstep(.6,1.05,r))*(1.-.6*smoothstep(.2,.1,length(e+vec2(0,.3))));
return c+(uA[o+3]*.5+.2)*(smoothstep(.45,.0,length(e-vec2(-.15,.12)))*.35+1.6*step(.975,h1(g+floor(uC.z*5.+w*9.))));}
if(t==6){// kanaviçe: her hücrede bir çarpı dikişi
vec2 q=p*6.;int C=int(floor(q.x))+120,R=int(floor(q.y))+240,s=R%30;vec2 f=fract(q)-.5;float a=abs(float(C%12)-5.5),b=float(s);int m=-1;
if(ax>3.)m=(C+R)%4==0?3:(R/2+(C%2))%3==0?2:1;
else if(s>24)m=(C+R)%2==0?3:(s==27?2:-1);
else if(a*a+(b-15.)*(b-15.)<4.)m=3;else if(a*a+(b-15.)*(b-15.)<17.&&!(a>1.&&a<2.&&b>17.))m=(C/12)%2==0?2:4;
else if(a<1.&&b<12.&&b>1.||abs(a-(b-3.)*.8)<.8&&b<8.&&b>3.||abs(a-(b-7.)*.8)<.6&&b<11.&&b>7.)m=1;
c*=.8+.25*smoothstep(.1,.3,length(f+.5-step(0.,f)));if(m<0)return c;
float u=smoothstep(.24,.08,abs(f.x-f.y)),v=smoothstep(.24,.08,abs(f.x+f.y));return mix(c*.7,uA[o+m]*(.78+.3*max(u,v*.6)),max(u,v)*smoothstep(.56,.42,max(abs(f.x),abs(f.y))));}
if(t==7){// ipek: tüylü kenarlı ikat, akan parıltı
float n=ns(vec2(p.x*26.,p.y*1.1))*.9+ns(vec2(p.x*60.,p.y*2.))*.35,y=p.y+n;vec2 q=vec2(mod(p.x+3.,2.)-1.,mod(y,5.2)-2.6);float e=abs(q.x)*1.5+abs(q.y)*.72;
c=e<.3?uA[o+3]:e<.62?uA[o+4]:e<.95?uA[o+2]:e<1.25?uA[o+1]:e<1.36?uA[o+3]:c;if(ax>3.)c=mod(y*1.6+step(0.,p.x)*.5,1.)<.5?uA[o+2]:abs(ax-3.38)<.12?uA[o+3]:uA[o+1];
float s=sin(p.y*.9+p.x*1.4+sin(p.x*3.+p.y*.35)*1.6);return c*(.86+.3*s*s)*(.93+.12*sin(p.x*190.));}
if(t==8){// hasır: geçmeli kalın şeritler
vec2 q=p*2.,i=floor(q),f=fract(q)-.5;bool s=mod(i.x+i.y,2.)<1.;vec2 g=s?f:f.yx;float n=s?i.y:i.x,h=1.-4.*g.y*g.y;
c=mix(c,uA[o+1],h1(vec2(n,s?1.:7.)));if(s&&mod(n,7.)<1.||!s&&(abs(n+.5)>5.&&abs(n+.5)<6.))c=uA[o+2];if(s&&mod(n,7.)>5.9)c=uA[o+4];
if(ax>3.)c=mod(floor(p.y*4.),2.)<1.?uA[o+3]:uA[o+2];
return c*(.45+.62*sqrt(max(h,0.)))*(.85+.25*ns(vec2(g.x*3.+n*7.,g.y*34.)))*(1.-.45*smoothstep(.32,.5,abs(g.x)));}
if(t==9){// saray halısı: göbek, rumi dal, çiçek
vec2 q=vec2(mod(p.x+3.,2.)-1.,mod(p.y,4.8)-2.4);if(ax>3.){vec2 b=vec2(ax-3.38,mod(p.y,.9)-.45);float r=length(b),a=atan(b.y,b.x),w=r*(1.+.22*cos(a*6.));return w<.08?uA[o+2]:w<.24?uA[o+4]:abs(ax-3.06)<.05||abs(ax-3.69)<.05?uA[o+2]:uA[o+1];}
float r=length(q*vec2(1.,.62)),a=atan(q.y*.62,q.x),w=r*(1.+.1*cos(a*12.)+.07*cos(a*6.));
if(w<.8){return w<.14?uA[o+2]:w<.3+.05*cos(a*8.)?uA[o+4]:w<.36+.05*cos(a*8.)?uA[o+2]:w<.6?(abs(sin(a*6.))*.5+.2>w*1.1?uA[o+3]:uA[o+1]):w<.66?uA[o+2]:w<.74?uA[o+4]:uA[o+2];}
float l=q.x-.62*sin(p.y*2.618),z=mod(p.y+step(0.,l)*.6,1.2)-.6;if(abs(l)<.035)return uA[o+2];vec2 u=vec2(abs(l)-.2,z);u=mat2(.8,.6,-.6,.8)*u;
if(length(u*vec2(1.,1.9))<.17)return length(u*vec2(1.,1.9))<.08?uA[o+2]:uA[o+4];return c;}
vec2 g=vec2(floor((p.x+3.)/2.),floor(p.y/2.)),f=fract(vec2((p.x+3.)/2.,p.y/2.));if(ax>3.){g=vec2(p.x>0.?9.:7.,floor(p.y));f=vec2((ax-3.)/.75,fract(p.y));}
float r=h1(g+7.),b=h1(g+31.);int n=int(r*4.99),y=(n+1+int(b*3.9))%5;vec3 d=uA[o+y];c=uA[o+n];b=fract(b*7.);f*=2.;
bool w=b<.22?length(fract(f*2.)-.5)<.24:b<.42?fract((f.x+f.y)*2.)<.4:b<.6?fract(f.x*3.)<.5!=fract(f.y*3.)<.5:b<.78?abs(fract(f.y*2.)-.5)<abs(fract(f.x*2.)-.5)*.6+.12:false;
c=w?mix(c,d,.6):c;f=min(f,2.-f);float s=min(f.x,f.y);if(s<.035)c*=.35;if(abs(s-.12)<.03&&fract((p.x+p.y)*3.)<.6)c=uA[3+o];return c;}
void main(){vec2 p=vec2(vW.x,vW.z+uC.w),dy=dFdy(p);float k=sd(vW.z),ax=abs(p.x),fw=length(dy),d=vW.z,hb=0.;
for(int i=0;i<8;i++){vec4 H=uH[i];if(H.y<=H.x)continue;float j=ns(vec2(p.x*9.,H.w))*.3,e=max(max(H.x+j-d,d-H.y+j),max(H.z-p.x,p.x-H.w)+.12*ns(vec2(p.y*7.,3.)));
if(e<0.){float t=fract(p.x*8.);if(e<-.5*h1(vec2(floor(p.x*8.),H.w))-.12||abs(t-.5)>.22){vec2 g=vQ.xy/vQ.z*46.;
// yırtıktan kumaşın öbür yüzünün göğü görünür
vec3 w=mix(uS[9]*1.3+vec3(1.,.85,.5)*step(.78,h1(floor(g)))*smoothstep(.2,.08,length(fract(g)-.5)),mix(uS[6],uS[8],.85)*.75,k);
o=fin(w*mix(.3,1.,smoothstep(.0,-.7,e)),1.,k);return;}hb=max(hb,.6);}else hb=max(hb,smoothstep(.3,.0,e));}
if(ax>3.75&&(abs(fract(p.y*5.+sin(p.y*3.+ax*4.)*.3)-.5)>.27||ax>4.15+.12*sin(p.y*31.)))discard;
float wx=floor(p.x*8.),un=d-uB.w-h1(vec2(wx,floor(p.y*2.)))*9.-ns(vec2(wx*.3,p.y*.2))*10.;if(un>0.&&abs(fract(p.x*8.)-.5)>.2)discard;
bool nx=d>uB.z;int t=int((nx?uB.y:uB.x)+.5),ob=nx?10:0;vec3 a=vec3(0),b=a;
int n=fw<.05?2:3;for(int i=0;i<n;i++){vec2 q=p+dy*(n<3?float(i)*.5-.25:float(i)*.34-.34);q.x=clamp(q.x,-3.74,3.74);if(k<.999)a+=pat(q,t,ob);if(k>.001)b+=pat(q,t,ob+5);}
vec3 c=mix(a,b,k)/float(n),v=mix(uA[ob]*.7+uA[ob+1]*.2+uA[ob+2]*.1,uA[ob+5]*.7+uA[ob+6]*.2+uA[ob+7]*.1,k);
c=mix(c,v,ax<3.?(.32+.34*smoothstep(-3.,7.,d))*(t==6||t==9?.7:t>3?.45:1.)+.3*smoothstep(.3,1.3,fw):.7*smoothstep(.3,1.3,fw));
if(ax>3.75||un>0.||hb>.5)c=mix(uA[ob+3],uA[ob+8],k)*.8;
c=mix(c,mix(uA[ob+3],uA[ob+8],k),.5*smoothstep(.05,.03,abs(ax-1.))*step(fract(p.y*.8),.55)*(1.-smoothstep(.5,1.5,fw)));
float sm=abs(d-uB.z);if(sm<.5)c=sm<.12?c*.3:fract(p.x*3.+sm)<.5&&sm<.4?mix(uA[3],uA[8],k):c;
float h=0.,g=1.-smoothstep(.3,1.,fwidth(p.x*16.)+fwidth(p.y*24.)*.4);
if(g>0.&&t!=2&&t!=5&&t!=8){vec2 q=p*vec2(16.,24.),i=floor(q),f=fract(q)-.5;f=mod(i.x+i.y,2.)<.5?f:f.yx;h=(1.-4.*f.y*f.y)*(.6+.4*(1.-4.*f.x*f.x));c*=mix(1.,.7+.42*h,g);h*=.013*g;}
vec3 N=normalize(vec3(-dFdx(vW.y)/max(abs(dFdx(vW.x)),1e-4)*.0,1,-(dsp(d+.3)-dsp(d-.3))/.6));if(h>0.)N=bmp(N,h);
vec3 V=normalize(-vQ);float s=shd(vW),q=abs(d-uW.w)-uW.x;
if(t==7)c+=c*pow(max(dot(reflect(-V,N),L),0.),6.)*.9;if(ax<3.)c*=.86;vec3 r=lit(c*(1.-.45*hb*step(hb,.55)),N,V,s,.5,k)*mix(1.,.8,smoothstep(3.,3.7,ax)*step(ax,3.75));
r*=1.-.5*uP.w*smoothstep(1.25,.25,length(vec2(vW.x-uP.x,d*.9)));r+=c*c*k*(ax<3.?1.1:1.6)+mix(uS[0],uS[1],1.-uW.y)*exp(-q*q*.6)*.9*step(uW.x,150.);o=fin(r,1.,k);}"""
// yorgan tepeleri
const val VT = GC + """layout(location=0)in vec2 p;out vec3 vW,vQ,vN;void main(){float x=sign(p.x)*pow(abs(p.x),1.7)*80.,z=-14.-mod(uC.w,2.)+floor(p.y*84.+.5)*2.;vec2 q=vec2(x,z);float h=ter(q);
vW=vec3(x,h,z);vN=normalize(vec3(h-ter(q+vec2(.8,0)),.8,h-ter(q+vec2(0,.8))));vec3 w=bend(vW);vQ=w-uE;gl_Position=uV*vec4(w,1);}"""
const val FT = GF + """in vec3 vN;uniform vec3 uQ[8];void main(){float k=sd(vW.z);vec2 p=vec2(vW.x,vW.z+uC.w),q=mat2(.8,.6,-.6,.8)*p/5.2;q+=.12*sin(q.yx*2.3);vec2 g=floor(q),f=fract(q);
float r=h1(g),b=h1(g+9.),fw=length(fwidth(q))*3.;int i=int(r*3.99);vec3 c=mix(uQ[i],uQ[i+4],k),d=mix(uQ[(i+1+int(b*2.9))%4],uQ[(i+1+int(b*2.9))%4+4],k);
f*=5.;b=fract(b*13.);float w=b<.3?smoothstep(.32,.28,length(fract(f)-.5)):b<.5?smoothstep(.45,.5,abs(fract(f.x+f.y)-.5)*2.):b<.65?float(fract(f.x)<.5!=fract(f.y)<.5):0.;
c=mix(c,d,w*.5*(1.-smoothstep(.2,.9,fw)));f=min(f,5.-f);float s=min(f.x,f.y),h=1.-exp(-s*1.6);
c*=mix(1.,.5+.6*h,1.-smoothstep(.6,1.6,fw));if(abs(s-.34)<.05&&fract((f.x+f.y)*1.6)<.55)c=mix(c,mix(vec3(.9),vec3(.3,.8,.9),k),1.-smoothstep(.1,.35,fw));
vec3 N=bmp(normalize(vN),(h*.55+ns(p*9.)*.015*(1.-smoothstep(.1,.3,fw)))*(1.-smoothstep(.5,1.5,fw))),V=normalize(-vQ);
o=fin(lit(c,N,V,shd(vW),.6,k)*mix(.35,1.,smoothstep(-8.,-2.,vW.y))+c*c*k*.35,1.,k);}"""
// gökyüzü: keçe ufuk, düğme güneş, sırma yıldızlar
const val VQ = """out vec2 v;void main(){v=vec2(gl_VertexID%2*4-1,gl_VertexID/2*4-1);gl_Position=vec4(v,.9999,1);}"""
const val FS = GC + """in vec2 v;out vec4 o;uniform vec4 uK;uniform vec3 uQ[8];
float cl(vec2 p,float s){vec2 i=vec2(floor(p.x),s);p.x=fract(p.x)-.5+(h1(i)-.5)*.3;p.y-=(h1(i+3.)-.5)*.12;float r=.07+.05*h1(i+5.),d=length(p)-r;d=min(d,length(p-vec2(r*1.1,-r*.25))-r*.72);d=min(d,length(p+vec2(r*1.15,r*.2))-r*.66);d=min(d,length(p-vec2(r*.35,r*.55))-r*.6);return max(d,-p.y-r*.5);}
void main(){vec2 p=vec2(v.x*uK.x,v.y)*uK.y;p.y-=uK.z;float k=sd(70.),y=max(p.y,0.),t=uC.z;
vec3 h=mix(uS[6],uS[7],k),c=mix(h,mix(uS[8],uS[9],k),smoothstep(0.,.42,y));c*=.95+.1*ns(gl_FragCoord.xy*.35);
vec2 q=p-vec2(.15,.27);float r=length(q),a=atan(q.y,q.x)+t*.05;vec3 sn=mix(vec3(1.,.62,.12),vec3(.5,.55,.72),k);
if(k>.01){vec2 g=(p+vec2(uK.w*.3,0))*11.,i=floor(g);for(int j=0;j<2;j++){vec2 e=i-vec2(j,0),s=e+.3+.4*vec2(h1(e),h1(e+5.)),n=e+vec2(1,0),z=n+.3+.4*vec2(h1(n),h1(n+5.));
float w=h1(e+2.),l=length(g-s),u;c+=k*mix(vec3(1.,.8,.4),vec3(.5,.9,1.),w)*(smoothstep(.09,.05,l)*(.6+.4*sin(t*2.+w*40.))+.2*exp(-l*15.));
if(w>.55){vec2 b=z-s;u=clamp(dot(g-s,b)/dot(b,b),0.,1.);c+=k*vec3(.35,.4,.6)*smoothstep(.022,.008,length(g-s-b*u))*step(fract(u*7.),.6);}}}
float ry=abs(fract(a*2.546)-.5);c=mix(c,sn,step(abs(r-.125),.018)*smoothstep(.16,.13,ry*r*9.)*(1.-k*.7));c+=sn*.16*exp(-r*7.);float hz=sin(a*7.+t*.12)*.5+sin(a*12.-t*.17)*.3+sin(a*23.+t*.1)*.2;c+=sn*(1.-k*.8)*.17*smoothstep(-.1,.9,hz)*smoothstep(.1,.2,r)*exp(-r*2.1);
if(r<.088){float e=r/.088;vec3 b=sn*(.75+.35*smoothstep(1.,.8,e));b*=1.-.35*smoothstep(.05,0.,abs(e-.74));b+=.16*smoothstep(.4,-.6,dot(q,vec2(.7,-.7))/.088);
vec2 z=abs(mat2(cos(.4),-sin(.4),sin(.4),cos(.4))*q)-.021;float w=length(z);b=mix(b,vec3(.25,.1,.05)*(1.-k)+k*.08,smoothstep(.0125,.0105,w));
if(min(abs(z.x+.0),abs(z.y))<.0042&&max(z.x,z.y)<.004)b=mix(vec3(.85,.16,.18),vec3(.3,.85,.9),k);c=b;}
for(int j=0;j<2;j++){float s=float(j);vec2 z=vec2(p.x*(1.5-s*.4)+uK.w*(.35+s*.25)+t*(.006+.004*s)+s*.37,p.y-.33+s*.17);float d=cl(z,s);vec3 w=mix(vec3(1.,.97,.9),uS[9]*2.2+.03,k);
c*=1.-.16*smoothstep(.03,-.02,cl(z+vec2(.012,.016),s));c=mix(c,w*(.9+.12*ns(gl_FragCoord.xy*.3))*(.88+.12*smoothstep(-.1,.1,z.y)),smoothstep(.002,-.002,d));
c=mix(c,mix(vec3(.62,.72,.8),vec3(.5,.55,.85),k),smoothstep(.0022,.001,abs(d+.011))*step(fract((z.x+z.y)*34.),.6));}
for(int j=0;j<2;j++){float s=float(j),x=p.x*(3.+s)+uK.w*(1.2+s)+s*4.,f=.055-.03*s+.02*sin(x*1.7+k*2.)+.012*sin(x*3.9+s+k*3.);vec3 w=mix(mix(uQ[j],uQ[j+4],k),h,.62-.22*s);
c*=1.-.12*smoothstep(f+.012,f-.002,p.y);c=mix(c,w,smoothstep(f+.0015,f-.0015,p.y));c=mix(c,w*1.25+.04,smoothstep(.0018,.0008,abs(p.y-f+.007))*step(fract(x*9.),.6));}
c*=1.25-.25*k;c=c*(2.51*c+.03)/(c*(2.43*c+.59)+.14);o=vec4(pow(clamp(c,0.,1.),vec3(.4545)),1);}"""
// son işlem: bulanıklık zinciri ve birleştirme
const val FD = """in vec2 v;out vec4 o;uniform sampler2D uT;uniform vec4 uD;void main(){vec2 u=v*.5+.5;vec4 s=vec4(0);
if(uD.z>0.){for(int i=0;i<4;i++)s+=vec4(texture(uT,u+uD.xy*(vec2(i%2,i/2)-.5)).rgb,0)*.25;s.a=clamp((max(s.r,max(s.g,s.b))-uD.z)*3.,0.,1.);}
else{s=texture(uT,u)*.227;for(int i=1;i<5;i++){vec2 d=uD.xy*float(i);float w=i==1?.194:i==2?.121:i==3?.054:.016;s+=(texture(uT,u+d)+texture(uT,u-d))*w;}}o=s;}"""
const val FC = """in vec2 v;out vec4 o;uniform sampler2D uT,uB2;uniform vec4 uD,uF,uK;void main(){vec2 u=v*.5+.5;float r=dot(v,v);
vec2 z=u+(u-.5)*uD.z*.035*r;vec3 c=texture(uT,z).rgb;if(uD.z>.01){c.r=texture(uT,z+(u-.5)*.005*uD.z).r;c.b=texture(uT,z-(u-.5)*.005*uD.z).b;}
// hızda kenarlardan merkeze akan bulanıklık
if(uD.z>.03&&uD.y>0.){vec2 e=(u-.5)*min(uD.z,.8)*.05*smoothstep(.12,1.1,r);vec3 w=c;for(int i=1;i<6;i++)w+=texture(uT,z-e*float(i)).rgb;c=w/6.;}
vec4 b=texture(uB2,z);c=mix(c,b.rgb,uD.w*clamp(smoothstep(.66,.95,u.y)*.75+smoothstep(.1,0.,u.y),0.,1.));c+=b.rgb*b.a*uD.x;
// güneşten taşan ışık demetleri
if(uD.y>0.){vec2 g=vec2(.15/(uK.x*uK.y),(.27+uK.z)/uK.y)*.5+.5,d=(g-u)*.085,q=u;vec3 w=vec3(0);float e=1.;for(int i=0;i<10;i++){q+=d;vec4 s=texture(uB2,q);w+=s.rgb*s.a*e;e*=.9;}c+=w*uD.y*smoothstep(1.35,.2,length((u-g)*vec2(uK.x,1.)));}
c*=1.-.2*r*r*.5;c=mix(c,uF.rgb,uF.a*smoothstep(.1,1.6,r));float ly=dot(c,vec3(.3,.59,.11));c=max(mix(vec3(ly),c,1.13),0.);c*=mix(vec3(.95,.98,1.06),vec3(1.05,1.,.95),smoothstep(.1,.8,ly));c=mix(c,c*c*(3.-2.*c),.3);vec3 q=fract(vec3(gl_FragCoord.xyx)*.1031);q+=dot(q,q.yzx+33.33);o=vec4(c+(fract((q.x+q.y)*q.z)-.5)/200.,1);}"""
}
