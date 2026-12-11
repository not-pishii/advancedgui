package me.supcheg.advancedgui.code.processor;

import com.palantir.javapoet.CodeBlock;
import com.palantir.javapoet.FieldSpec;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.ParameterSpec;
import com.palantir.javapoet.TypeName;
import com.palantir.javapoet.TypeSpec;
import lombok.RequiredArgsConstructor;

import javax.lang.model.element.Modifier;
import javax.lang.model.element.Name;
import javax.lang.model.type.ReferenceType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.palantir.javapoet.CodeBlock.joining;
import static com.palantir.javapoet.MethodSpec.methodBuilder;
import static me.supcheg.advancedgui.code.processor.SharedNames.ADD_PREFIX;
import static me.supcheg.advancedgui.code.processor.SharedNames.PUT_PREFIX;
import static me.supcheg.advancedgui.code.processor.StringUtil.capitalize;

@RequiredArgsConstructor
class BuilderImplTypeGenerator extends TypeGenerator {
    private final CollectionMethodsResolver collectionResolver;
    private final Annotations annotations;

    @Override
    TypeSpec generate(Names names, List<? extends Property> properties) {
        var genericTypes = TypeNames.genericTypes(names.builderImpl());
        var builder = TypeSpec.classBuilder(genericTypes.raw())
                .addTypeVariables(genericTypes.generics())
                .addSuperinterface(names.builder());

        new FieldGenerator(builder).scan(properties);

        var noArgsConstructorBuilder = MethodSpec.constructorBuilder();
        new NoArgsConstructorGenerator(noArgsConstructorBuilder).scan(properties);
        builder.addMethod(noArgsConstructorBuilder.build());

        var objectCopyConstructorBuilder = MethodSpec.constructorBuilder()
                .addParameter(
                        ParameterSpec.builder(names.objectImpl(), "impl")
                                .addAnnotations(annotations.nonNull())
                                .build()
                );
        new ObjectCopyConstructorGenerator(objectCopyConstructorBuilder).scan(properties);
        builder.addMethod(objectCopyConstructorBuilder.build());

        new SetterMethodGenerator(builder, names.builderImpl()).scan(properties);
        new GetterMethodGenerator(builder).scan(properties);

        var buildMethodBuilder = MethodSpec.methodBuilder("build")
                .addAnnotations(annotations.nonNull())
                .addAnnotation(Override.class)
                .addModifiers(Modifier.PUBLIC)
                .returns(names.objectImpl());

        var buildMethodCodeBuilder = CodeBlock.builder();
        buildMethodBuilder.addCode("return new $T($[\n", names.objectImpl());

        var statements = new ArrayList<CodeBlock>();
        new BuildMethodCodeGeneratorGenerator(statements).scan(properties);
        buildMethodBuilder.addCode(statements.stream().collect(joining(",\n")));

        buildMethodCodeBuilder.add("\n$]);");
        buildMethodBuilder.addCode(buildMethodCodeBuilder.build());

        builder.addMethod(buildMethodBuilder.build());

        return builder.build();
    }

    @RequiredArgsConstructor
    private class FieldGenerator extends GenerationPropertyVisitor {
        private final TypeSpec.Builder builder;

        @Override
        public void visitObject(Property.Object property) {
            builder.addField(
                    FieldSpec.builder(property.typename(), property.name())
                            .addModifiers(Modifier.PRIVATE)
                            .addAnnotations(annotations.nullable())
                            .build()
            );
        }

        @Override
        public void visitPrimitive(Property.Primitive property) {
            builder.addField(
                    FieldSpec.builder(property.typename().box(), property.name())
                            .addModifiers(Modifier.PRIVATE)
                            .addAnnotations(annotations.nullable())
                            .build()
            );
        }

        @Override
        public void visitObjectCollection(Property.ObjectCollection property) {
            builder.addField(
                    FieldSpec.builder(property.typename(), property.name())
                            .addModifiers(Modifier.PRIVATE, Modifier.FINAL)
                            .addAnnotations(annotations.nonNull())
                            .build()
            );
        }

        @Override
        void visitObjectObjectMap(Property.ObjectObjectMap property) {
            builder.addField(
                    FieldSpec.builder(property.typename(), property.name())
                            .addModifiers(Modifier.PRIVATE, Modifier.FINAL)
                            .addAnnotations(annotations.nonNull())
                            .build()
            );
        }
    }

    @RequiredArgsConstructor
    private class NoArgsConstructorGenerator extends GenerationPropertyVisitor {
        private final MethodSpec.Builder builder;

        @Override
        public void visitPrimitive(Property.Primitive property) {
            // nothing
        }

        @Override
        public void visitObjectCollection(Property.ObjectCollection property) {
            var collection = collectionResolver.methodsFor(property.type());

            switch (collection.emptyMutableFactory()) {
                case CollectionMethods.ConstructorEmptyFactory(ReferenceType implementationErasedType) ->
                        builder.addCode("this.$L = new $T<>();\n", property.name(), implementationErasedType);
                case CollectionMethods.MethodEmptyFactory(ReferenceType containingErasedType, Name methodname) ->
                        builder.addCode("this.$L = $T.$L();\n", property.name(), containingErasedType, methodname);
            }
        }

        @Override
        public void visitObject(Property.Object property) {
            // nothing
        }

        @Override
        void visitObjectObjectMap(Property.ObjectObjectMap property) {
            builder.addCode("this.$L = new $T<>();\n", property.name(), HashMap.class);
        }
    }

    @RequiredArgsConstructor
    private class ObjectCopyConstructorGenerator extends GenerationPropertyVisitor {
        private final MethodSpec.Builder builder;

        @Override
        public void visitObject(Property.Object property) {
            builder.addCode("this.$L = impl.$L();\n", property.name(), property.name());
        }

        @Override
        public void visitPrimitive(Property.Primitive property) {
            builder.addCode("this.$L = impl.$L();\n", property.name(), property.name());
        }

        @Override
        public void visitObjectCollection(Property.ObjectCollection property) {
            var collection = collectionResolver.methodsFor(property.type());

            switch (collection.copyMutableFactory()) {
                case CollectionMethods.ConstructorCopyFactory(ReferenceType implementationErasedType) ->
                        builder.addCode("this.$L = new $T<>(impl.$L());\n", property.name(), implementationErasedType, property.name());
                case CollectionMethods.MethodCopyFactory(ReferenceType containingErasedType, Name methodname) ->
                        builder.addCode("this.$L = $T.$L(impl.$L());\n", property.name(), containingErasedType, methodname, property.name());
            }
        }

        @Override
        void visitObjectObjectMap(Property.ObjectObjectMap property) {
            builder.addCode("this.$L = new $T<>(impl.$L());\n", property.name(), HashMap.class, property.name());
        }
    }

    @RequiredArgsConstructor
    private class SetterMethodGenerator extends GenerationPropertyVisitor {
        private final TypeSpec.Builder builder;
        private final TypeName builderType;

        @Override
        public void visitObject(Property.Object property) {
            var code = CodeBlock.builder();
            if (!property.nullable()) {
                code.add(requireNonNull(property));
            }
            code.add("this.$L = $L;\n", property.name(), property.name());
            code.add("return this;");

            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(property.typename(), property.name())
                                            .addAnnotations(property.nullable() ? annotations.nullable() : annotations.nonNull())
                                            .build()
                            )
                            .addCode(code.build())
                            .returns(builderType)
                            .build()
            );
        }

        @Override
        public void visitPrimitive(Property.Primitive property) {
            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(property.typename(), property.name())
                            .addCode("this.$L = $L;\n", property.name(), property.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );
        }

        @Override
        public void visitObjectCollection(Property.ObjectCollection property) {
            var element = property.element();

            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(property.typename(), property.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addCode(requireNonNull(property))
                            .addCode("this.$L.clear();\n", property.name())
                            .addCode("this.$L.addAll($L);\n", property.name(), property.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );

            builder.addMethod(
                    methodBuilder(element.name())
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(element.typename(), element.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addCode(requireNonNull(element))
                            .addCode("this.$L.clear();\n", property.name())
                            .addCode("this.$L.add($L);\n", property.name(), element.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );

            builder.addMethod(
                    methodBuilder(ADD_PREFIX + capitalize(property.name()))
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(property.typename(), property.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addCode(requireNonNull(property))
                            .addCode("this.$L.addAll($L);\n", property.name(), property.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );

            builder.addMethod(
                    methodBuilder(ADD_PREFIX + capitalize(element.name()))
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(element.typename(), element.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addCode(requireNonNull(element))
                            .addCode("this.$L.add($L);\n", property.name(), element.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );
        }

        @Override
        void visitObjectObjectMap(Property.ObjectObjectMap property) {
            var key = property.key();
            var value = property.value();

            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(property.typename(), property.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addCode(requireNonNull(property))
                            .addCode("this.$L.clear();\n", property.name())
                            .addCode("this.$L.putAll($L);\n", property.name(), property.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );

            builder.addMethod(
                    methodBuilder(PUT_PREFIX + capitalize(property.name()))
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(property.typename(), property.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addCode(requireNonNull(property))
                            .addCode("this.$L.putAll($L);\n", property.name(), property.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );

            builder.addMethod(
                    methodBuilder(PUT_PREFIX + capitalize(value.name()))
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addParameter(
                                    ParameterSpec.builder(key.typename(), key.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addParameter(
                                    ParameterSpec.builder(value.typename(), value.name())
                                            .addAnnotations(annotations.nonNull())
                                            .build()
                            )
                            .addCode(requireNonNull(key))
                            .addCode(requireNonNull(value))
                            .addCode("this.$L.put($L, $L);\n", property.name(), key.name(), value.name())
                            .addCode("return this;")
                            .returns(builderType)
                            .build()
            );
        }
    }

    @RequiredArgsConstructor
    private class GetterMethodGenerator extends GenerationPropertyVisitor {
        private final TypeSpec.Builder builder;

        @Override
        public void visitObject(Property.Object property) {
            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nullable())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addCode("return $L;", property.name())
                            .returns(property.typename())
                            .build()
            );
        }

        @Override
        public void visitPrimitive(Property.Primitive property) {
            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nullable())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addCode("return $L;", property.name())
                            .returns(property.typename().box())
                            .build()
            );
        }

        @Override
        public void visitObjectCollection(Property.ObjectCollection property) {
            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addCode("return $L;", property.name())
                            .returns(property.typename())
                            .build()
            );
        }

        @Override
        void visitObjectObjectMap(Property.ObjectObjectMap property) {
            builder.addMethod(
                    methodBuilder(property.name())
                            .addAnnotations(annotations.nonNull())
                            .addAnnotation(Override.class)
                            .addModifiers(Modifier.PUBLIC)
                            .addCode("return $L;", property.name())
                            .returns(property.typename())
                            .build()
            );
        }
    }

    @RequiredArgsConstructor
    private class BuildMethodCodeGeneratorGenerator extends GenerationPropertyVisitor {
        private final List<CodeBlock> blocks;

        @Override
        public void visitObject(Property.Object property) {
            if (property.nullable()) {
                blocks.add(CodeBlock.of("this.$N", property.name()));
            } else {
                blocks.add(CodeBlock.of("$T.requireNonNull(this.$N, $S)", Objects.class, property.name(), property.name()));
            }
        }

        @Override
        public void visitPrimitive(Property.Primitive property) {
            blocks.add(CodeBlock.of("this.$N", property.name()));
        }

        @Override
        public void visitObjectCollection(Property.ObjectCollection property) {
            var collection = collectionResolver.methodsFor(property.type());

            switch (collection.copyImmutableFactory()) {
                case CollectionMethods.ConstructorCopyFactory(ReferenceType implementationErasedType) ->
                        blocks.add(CodeBlock.of("new $T<>(this.$L)", implementationErasedType, property.name()));
                case CollectionMethods.MethodCopyFactory(ReferenceType containingErasedType, Name methodname) ->
                        blocks.add(CodeBlock.of("$T.$L(this.$L)", containingErasedType, methodname, property.name()));
            }
        }

        @Override
        void visitObjectObjectMap(Property.ObjectObjectMap property) {
            blocks.add(CodeBlock.of("$T.copyOf(this.$L)", Map.class, property.name()));
        }
    }
}
