struct Sunlight {
    vec4 direction;
    vec4 ambient;
    vec4 diffuse;
    vec4 specular;
};

struct PointLight {
    vec4 posType;       // xyz = position, w = type (0=off, 1=stationary, 2=mobile)
    vec4 ambientRadius; // rgb = ambient, w = radius
    vec4 diffuse;
    vec4 specular;
};

vec3 CalcSunLight(Sunlight light, vec3 normal, vec3 viewDir, vec3 thisfragcol) {
    vec3 lightDir = normalize(light.direction.xyz);
    float diff = max(dot(normal, lightDir), 0.0);
    vec3 reflectDir = reflect(-lightDir, normal);
    float spec = pow(max(dot(viewDir, reflectDir), 0.0), 128.0);
    return clamp(light.ambient.rgb + light.diffuse.rgb * diff + light.specular.rgb * spec, 0.0, 1.0) * thisfragcol;
}

vec3 CalcPointLight(PointLight light, vec3 normal, vec3 fragPos, vec3 viewDir) {
    if (light.diffuse.r == 0.0 && light.diffuse.g == 0.0 && light.diffuse.b == 0.0)
        return vec3(0.0);
    float radius = light.ambientRadius.w;
    if (radius < 1.0)
        return vec3(0.0);

    vec3 toLight = light.posType.xyz - fragPos;
    float distance = length(toLight);
    if (distance > radius)
        return vec3(0.0);

    vec3 lightDir = normalize(toLight);
    float diff = max(dot(normal, lightDir), 0.0);
    vec3 reflectDir = reflect(-lightDir, normal);
    float spec = pow(max(dot(viewDir, reflectDir), 0.0), 128.0);
    float attenuation = clamp(1.0 - (distance * distance) / (radius * radius), 0.0, 1.0);
    attenuation *= attenuation;

    vec3 ambient = (diff > 0.0) ? light.ambientRadius.rgb : vec3(0.0);
    vec3 diffuse = light.diffuse.rgb * diff;
    vec3 specular = light.specular.rgb * spec;
    return (ambient + diffuse + specular) * attenuation;
}
