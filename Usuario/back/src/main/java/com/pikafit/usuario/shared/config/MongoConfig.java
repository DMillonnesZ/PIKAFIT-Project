package com.pikafit.usuario.shared.config;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.convert.DefaultMongoTypeMapper;
import org.springframework.data.mongodb.core.convert.MappingMongoConverter;

/**
 * Los documentos se guardan solo con los campos del contrato con el panel. Spring Data, por defecto, agrega un
 * campo "_class" con el nombre de la clase Java: eso ataría la base al código (al mover o renombrar una clase).
 * Aquí se desactiva; al leer, los documentos antiguos que lo tengan se leen igual.
 */
@Configuration(proxyBeanMethods = false)
class MongoConfig {

    @Bean
    static BeanPostProcessor documentosSinClaseJava() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String nombre) {
                if (bean instanceof MappingMongoConverter convertidor) {
                    convertidor.setTypeMapper(new DefaultMongoTypeMapper(null));
                }
                return bean;
            }
        };
    }
}
