Shader "SoundRoom/Surface"
{
    // 房子里的面不是纯色片：按面法线给主光、补光、边缘光，再按距离褪进背景色。
    // 目的是让评委戴上头显第一眼看到的是「有体积的房间」，不是「一堆彩色方块」。
    Properties
    {
        _BaseColor ("Color", Color) = (1,1,1,1)
        _MainTex ("Texture", 2D) = "white" {}
        _Ambient ("Ambient", Range(0,1)) = 0.30
        _Fill ("Fill", Range(0,1)) = 0.26
        _Sky ("Sky Bounce", Range(0,1)) = 0.14
        _Rim ("Rim", Range(0,2)) = 0.42
        _RimColor ("Rim Color", Color) = (0.42,0.60,0.86,1)
        _GroundTint ("Ground Shade", Range(0,0.6)) = 0.20
        _FloorY ("Floor Height From Eye", Float) = -1.6
        _DepthColor ("Depth Color", Color) = (0.03,0.035,0.05,1)
        _DepthNear ("Depth Start", Float) = 2.0
        _DepthFar ("Depth End", Float) = 10.0
        _DepthStrength ("Depth Strength", Range(0,1)) = 0.8
    }

    SubShader
    {
        Tags { "Queue"="Geometry" "RenderType"="Opaque" "RenderPipeline"="UniversalPipeline" }

        Pass
        {
            Name "Forward"
            Tags { "LightMode" = "UniversalForward" }

            HLSLPROGRAM
            #pragma vertex vert
            #pragma fragment frag
            #pragma target 3.0
            #include "Packages/com.unity.render-pipelines.universal/ShaderLibrary/Core.hlsl"
            #include "Packages/com.unity.render-pipelines.universal/ShaderLibrary/Lighting.hlsl"

            CBUFFER_START(UnityPerMaterial)
                float4 _BaseColor;
                float4 _MainTex_ST;
                float4 _RimColor;
                float4 _DepthColor;
                float _Ambient;
                float _Fill;
                float _Sky;
                float _Rim;
                float _GroundTint;
                float _FloorY;
                float _DepthNear;
                float _DepthFar;
                float _DepthStrength;
            CBUFFER_END

            TEXTURE2D(_MainTex);
            SAMPLER(sampler_MainTex);

            struct Attributes
            {
                float4 positionOS : POSITION;
                float3 normalOS   : NORMAL;
                float2 uv         : TEXCOORD0;
            };

            struct Varyings
            {
                float4 positionCS : SV_POSITION;
                float3 positionWS : TEXCOORD1;
                float3 normalWS   : TEXCOORD2;
                float2 uv         : TEXCOORD0;
            };

            Varyings vert (Attributes v)
            {
                Varyings o;
                VertexPositionInputs p = GetVertexPositionInputs(v.positionOS.xyz);
                o.positionCS = p.positionCS;
                o.positionWS = p.positionWS;
                o.normalWS = TransformObjectToWorldNormal(v.normalOS);
                o.uv = TRANSFORM_TEX(v.uv, _MainTex);
                return o;
            }

            half4 frag (Varyings i) : SV_Target
            {
                half3 n = normalize(i.normalWS);
                half4 tex = SAMPLE_TEXTURE2D(_MainTex, sampler_MainTex, i.uv);
                half3 base = tex.rgb * _BaseColor.rgb;

                // 主光：URP 里最亮的方向光。场景没有方向光时这里为 0，环境项仍然把面照亮，不会黑屏。
                Light mainLight = GetMainLight();
                half ndl = saturate(dot(n, -mainLight.direction));
                half3 lit = base * (_Ambient + ndl * mainLight.color);

                // 补光：从另一侧来的弱光，避免背光面死黑。
                const float3 fillDir = float3(-0.45, 0.20, -0.62);
                half ndf = saturate(dot(n, -normalize(fillDir)));
                lit += base * ndf * _Fill;

                // 天空反弹：朝上的面多一点亮度。
                half sky = saturate(n.y * 0.5 + 0.5);
                lit += base * sky * _Sky;

                // 边缘光：把构件轮廓从暗背景里勾出来。
                half3 toEye = normalize(_WorldSpaceCameraPos - i.positionWS);
                half rim = pow(1.0h - saturate(dot(n, toEye)), 3.0h) * _Rim;
                lit += _RimColor.rgb * rim * saturate(0.45 + ndl);

                // 贴地的面压暗一点，房间才有底。
                half height = (i.positionWS.y - _WorldSpaceCameraPos.y) - _FloorY;
                half ground = saturate(height * 0.55 + 0.35);
                lit *= lerp(1.0h - _GroundTint, 1.0h, ground);

                // 亮色自发光：四个声部的颜色最大分量都是 1，石头、墙、地都低于 0.6。
                // 于是「会响的那几块自带光」，合龙时四块一起亮；建筑本身不发光。
                // 放在空气透视之前，远处声部的光才会跟着一起褪。
                half maxc = max(base.r, max(base.g, base.b));
                lit += base * (pow(saturate(maxc), 8.0) * 0.9);

                // 空气透视：远处的面向背景色褪进去，纵深立刻出来。
                half dist = distance(_WorldSpaceCameraPos, i.positionWS);
                half depthT = saturate((dist - _DepthNear) / max(0.001, _DepthFar - _DepthNear));
                lit = lerp(lit, _DepthColor.rgb, depthT * _DepthStrength);

                return half4(lit, 1.0);
            }
            ENDHLSL
        }
    }
    FallBack Off
}
